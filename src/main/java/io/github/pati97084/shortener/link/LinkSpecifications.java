package io.github.pati97084.shortener.link;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

final class LinkSpecifications {

    private LinkSpecifications() {
    }

    /** Links of one client, optionally filtered by free text (code, URL, title) and tag. */
    static Specification<ShortLink> forClient(Long clientId, String text, String tag) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("client").get("id"), clientId));

            if (text != null && !text.isBlank()) {
                String pattern = "%" + text.strip().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("code")), pattern),
                        cb.like(cb.lower(root.<String>get("targetUrl")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("title"), "")), pattern)));
            }
            if (tag != null && !tag.isBlank()) {
                Join<ShortLink, String> tags = root.join("tags");
                predicates.add(cb.equal(tags, tag.strip().toLowerCase(Locale.ROOT)));
                query.distinct(true);
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
