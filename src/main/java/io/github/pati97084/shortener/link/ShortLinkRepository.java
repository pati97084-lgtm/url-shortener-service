package io.github.pati97084.shortener.link;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShortLinkRepository extends JpaRepository<ShortLink, Long> {

    Optional<ShortLink> findByCode(String code);

    boolean existsByCode(String code);

    Page<ShortLink> findByClientId(Long clientId, Pageable pageable);

    @Query("""
            select l from ShortLink l
             where l.client.id = :clientId
               and (lower(l.code) like :pattern
                    or lower(l.targetUrl) like :pattern
                    or lower(coalesce(l.title, '')) like :pattern)
            """)
    Page<ShortLink> search(@Param("clientId") Long clientId, @Param("pattern") String pattern, Pageable pageable);

    /**
     * Counts a click with a single conditional UPDATE so concurrent redirects can never
     * push a link past its click limit. Returns 0 when the link stopped being redirectable
     * between the read and this update.
     */
    @Modifying
    @Query("""
            update ShortLink l
               set l.clickCount = l.clickCount + 1, l.lastClickedAt = :now
             where l.id = :id
               and l.active = true
               and (l.expiresAt is null or l.expiresAt > :now)
               and (l.maxClicks is null or l.clickCount < l.maxClicks)
            """)
    int registerClick(@Param("id") Long id, @Param("now") Instant now);
}
