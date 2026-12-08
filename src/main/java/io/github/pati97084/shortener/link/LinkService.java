package io.github.pati97084.shortener.link;

import io.github.pati97084.shortener.client.ApiClientRepository;
import io.github.pati97084.shortener.common.BusinessRuleException;
import io.github.pati97084.shortener.common.ConflictException;
import io.github.pati97084.shortener.common.NotFoundException;
import io.github.pati97084.shortener.common.PageResponse;
import io.github.pati97084.shortener.config.ShortenerProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Link management for API clients. Every operation is scoped to the calling client:
 * links owned by someone else are reported as not found rather than forbidden, so codes
 * belonging to other clients cannot be probed.
 */
@Service
@Transactional
public class LinkService {

    static final int MAX_GENERATION_ATTEMPTS = 5;
    static final int MAX_PAGE_SIZE = 100;
    static final int MAX_TAGS = 10;
    static final Pattern TAG_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,39}");

    private final ShortLinkRepository links;
    private final ApiClientRepository clients;
    private final ShortCodeGenerator codeGenerator;
    private final UrlValidator urlValidator;
    private final ShortenerProperties properties;
    private final Clock clock;
    private final Set<String> reservedCodes;

    public LinkService(ShortLinkRepository links, ApiClientRepository clients, ShortCodeGenerator codeGenerator,
                       UrlValidator urlValidator, ShortenerProperties properties, Clock clock) {
        this.links = links;
        this.clients = clients;
        this.codeGenerator = codeGenerator;
        this.urlValidator = urlValidator;
        this.properties = properties;
        this.clock = clock;
        this.reservedCodes = properties.reservedCodes().stream()
                .map(code -> code.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public LinkResponse create(Long clientId, CreateLinkRequest request) {
        Instant now = clock.instant();
        String targetUrl = urlValidator.validate(request.url());
        // Validate again after adding campaign parameters, which can push the URL over the length limit.
        targetUrl = urlValidator.validate(UtmBuilder.apply(targetUrl, request.utm()));
        requireFuture(request.expiresAt(), now);
        List<String> tags = normalizeTags(request.tags());
        String code = hasText(request.alias()) ? claimAlias(request.alias().strip()) : generateCode();

        ShortLink link = new ShortLink(code, targetUrl, normalizeTitle(request.title()),
                clients.getReferenceById(clientId), request.expiresAt(), request.maxClicks(), now);
        link.replaceTags(tags, now);
        return toResponse(links.save(link), now);
    }

    /**
     * Creates each link independently. Business rule failures (bad URL, alias taken, ...)
     * are reported per item; the rest of the batch still goes through.
     */
    public BulkCreateResponse createAll(Long clientId, BulkCreateRequest request) {
        List<BulkCreateResponse.Item> results = new ArrayList<>(request.links().size());
        for (int i = 0; i < request.links().size(); i++) {
            try {
                results.add(BulkCreateResponse.Item.success(i, create(clientId, request.links().get(i))));
            } catch (BusinessRuleException | ConflictException e) {
                results.add(BulkCreateResponse.Item.failure(i, e.getMessage()));
            }
        }
        return BulkCreateResponse.of(results);
    }

    @Transactional(readOnly = true)
    public PageResponse<LinkResponse> list(Long clientId, String query, String tag, int page, int size) {
        Instant now = clock.instant();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<ShortLink> result = links.findAll(LinkSpecifications.forClient(clientId, query, tag), pageable);
        return PageResponse.from(result, link -> toResponse(link, now));
    }

    @Transactional(readOnly = true)
    public LinkResponse get(Long clientId, String code) {
        return toResponse(requireOwnedLink(clientId, code), clock.instant());
    }

    public LinkResponse update(Long clientId, String code, UpdateLinkRequest request) {
        ShortLink link = requireOwnedLink(clientId, code);
        Instant now = clock.instant();

        if (request.url() != null) {
            link.changeTarget(urlValidator.validate(request.url()), now);
        }
        if (request.title() != null) {
            link.changeTitle(normalizeTitle(request.title()), now);
        }
        if (Boolean.TRUE.equals(request.removeExpiry())) {
            if (request.expiresAt() != null) {
                throw new BusinessRuleException("Use either expiresAt or removeExpiry, not both");
            }
            link.changeExpiry(null, now);
        } else if (request.expiresAt() != null) {
            requireFuture(request.expiresAt(), now);
            link.changeExpiry(request.expiresAt(), now);
        }
        if (Boolean.TRUE.equals(request.removeClickLimit())) {
            if (request.maxClicks() != null) {
                throw new BusinessRuleException("Use either maxClicks or removeClickLimit, not both");
            }
            link.changeMaxClicks(null, now);
        } else if (request.maxClicks() != null) {
            link.changeMaxClicks(request.maxClicks(), now);
        }
        if (request.active() != null) {
            link.setActive(request.active(), now);
        }
        if (request.tags() != null) {
            link.replaceTags(normalizeTags(request.tags()), now);
        }
        return toResponse(link, now);
    }

    public void delete(Long clientId, String code) {
        links.delete(requireOwnedLink(clientId, code));
    }

    /** Loads a link owned by the given client, or fails with 404. */
    @Transactional(readOnly = true)
    public ShortLink requireOwnedLink(Long clientId, String code) {
        return links.findByCode(code)
                .filter(link -> link.isOwnedBy(clientId))
                .orElseThrow(() -> new NotFoundException("Short link", code));
    }

    static List<String> normalizeTags(Collection<String> tags) {
        if (tags == null) {
            return List.of();
        }
        TreeSet<String> normalized = new TreeSet<>();
        for (String tag : tags) {
            if (tag == null || tag.isBlank()) {
                continue;
            }
            String value = tag.strip().toLowerCase(Locale.ROOT);
            if (!TAG_PATTERN.matcher(value).matches()) {
                throw new BusinessRuleException("Invalid tag '" + tag.strip()
                        + "': use up to 40 letters, digits, '-' or '_'");
            }
            normalized.add(value);
        }
        if (normalized.size() > MAX_TAGS) {
            throw new BusinessRuleException("A link can have at most " + MAX_TAGS + " tags");
        }
        return List.copyOf(normalized);
    }

    private String claimAlias(String alias) {
        if (!ShortCodeGenerator.isValidAlias(alias)) {
            throw new BusinessRuleException("alias must be 3 to 32 characters of letters, digits, '-' or '_'");
        }
        if (isReserved(alias)) {
            throw new BusinessRuleException("alias '" + alias + "' is reserved");
        }
        if (links.existsByCode(alias)) {
            throw new ConflictException("alias '" + alias + "' is already taken");
        }
        return alias;
    }

    private String generateCode() {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String candidate = codeGenerator.randomCode(properties.codeLength());
            if (!isReserved(candidate) && !links.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique code after "
                + MAX_GENERATION_ATTEMPTS + " attempts");
    }

    private boolean isReserved(String code) {
        return reservedCodes.contains(code.toLowerCase(Locale.ROOT));
    }

    private static void requireFuture(Instant expiresAt, Instant now) {
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new BusinessRuleException("expiresAt must be in the future");
        }
    }

    private static String normalizeTitle(String title) {
        return hasText(title) ? title.strip() : null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    LinkResponse toResponse(ShortLink link, Instant now) {
        return new LinkResponse(
                link.getCode(),
                properties.shortUrl(link.getCode()),
                link.getTargetUrl(),
                link.getTitle(),
                link.getTags().stream().sorted().toList(),
                link.statusAt(now),
                link.isActive(),
                link.getExpiresAt(),
                link.getMaxClicks(),
                link.getClickCount(),
                link.getCreatedAt(),
                link.getUpdatedAt(),
                link.getLastClickedAt());
    }
}
