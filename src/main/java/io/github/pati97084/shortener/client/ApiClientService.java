package io.github.pati97084.shortener.client;

import io.github.pati97084.shortener.common.NotFoundException;
import io.github.pati97084.shortener.config.ShortenerProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues and verifies API keys. Keys look like {@code sk_} followed by 32 random
 * base-62 characters; only their SHA-256 hash is stored.
 */
@Service
@Transactional
public class ApiClientService {

    static final String KEY_PREFIX = "sk_";
    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int RANDOM_LENGTH = 32;
    private static final int DISPLAY_PREFIX_LENGTH = 10;

    private final SecureRandom random = new SecureRandom();
    private final ApiClientRepository clients;
    private final ShortenerProperties properties;
    private final Clock clock;

    public ApiClientService(ApiClientRepository clients, ShortenerProperties properties, Clock clock) {
        this.clients = clients;
        this.properties = properties;
        this.clock = clock;
    }

    public CreatedApiClient create(CreateApiClientRequest request) {
        String apiKey = KEY_PREFIX + randomToken();
        int limit = request.rateLimitPerMinute() == null
                ? properties.defaultRateLimitPerMinute()
                : request.rateLimitPerMinute();
        ApiClient client = clients.save(new ApiClient(request.name().strip(), hash(apiKey),
                apiKey.substring(0, DISPLAY_PREFIX_LENGTH), limit, clock.instant()));
        return new CreatedApiClient(client.getId(), client.getName(), apiKey, client.getKeyPrefix(),
                client.getRateLimitPerMinute(), client.getCreatedAt());
    }

    /** Finds the active client owning this key, if any. */
    @Transactional(readOnly = true)
    public Optional<ApiClient> authenticate(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return Optional.empty();
        }
        return clients.findByKeyHash(hash(apiKey.strip())).filter(ApiClient::isActive);
    }

    @Transactional(readOnly = true)
    public List<ApiClientResponse> list() {
        return clients.findAllByOrderByIdAsc().stream().map(ApiClientResponse::from).toList();
    }

    public ApiClientResponse revoke(Long clientId) {
        ApiClient client = clients.findById(clientId).orElseThrow(() -> new NotFoundException("API client", clientId));
        client.revoke(clock.instant());
        return ApiClientResponse.from(client);
    }

    static String hash(String apiKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(apiKey.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String randomToken() {
        StringBuilder token = new StringBuilder(RANDOM_LENGTH);
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            token.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return token.toString();
    }
}
