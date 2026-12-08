package io.github.pati97084.shortener.click;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Aggregations return {@code [key, count]} rows; {@link LinkStatsService} turns them
 * into response records.
 */
public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByLinkIdAndOccurredOnGreaterThanEqual(Long linkId, LocalDate from);

    @Query("""
            select c.occurredOn, count(c) from ClickEvent c
             where c.link.id = :linkId and c.occurredOn >= :from
             group by c.occurredOn
             order by c.occurredOn
            """)
    List<Object[]> dailyCounts(@Param("linkId") Long linkId, @Param("from") LocalDate from);

    @Query("""
            select c.referrerHost, count(c) from ClickEvent c
             where c.link.id = :linkId and c.occurredOn >= :from
             group by c.referrerHost
             order by count(c) desc, c.referrerHost
            """)
    List<Object[]> referrerCounts(@Param("linkId") Long linkId, @Param("from") LocalDate from, Pageable pageable);

    @Query("""
            select c.browser, count(c) from ClickEvent c
             where c.link.id = :linkId and c.occurredOn >= :from
             group by c.browser
             order by count(c) desc, c.browser
            """)
    List<Object[]> browserCounts(@Param("linkId") Long linkId, @Param("from") LocalDate from, Pageable pageable);

    @Query("""
            select c.device, count(c) from ClickEvent c
             where c.link.id = :linkId and c.occurredOn >= :from
             group by c.device
             order by count(c) desc, c.device
            """)
    List<Object[]> deviceCounts(@Param("linkId") Long linkId, @Param("from") LocalDate from, Pageable pageable);

    @Query("""
            select c.countryCode, count(c) from ClickEvent c
             where c.link.id = :linkId and c.occurredOn >= :from
             group by c.countryCode
             order by count(c) desc, c.countryCode
            """)
    List<Object[]> countryCounts(@Param("linkId") Long linkId, @Param("from") LocalDate from, Pageable pageable);

    /** {@code [occurredAt, referrerHost, browser, device, countryCode]}, oldest first. */
    @Query("""
            select c.occurredAt, c.referrerHost, c.browser, c.device, c.countryCode from ClickEvent c
             where c.link.id = :linkId and c.occurredOn >= :from and c.occurredOn <= :to
             order by c.occurredAt, c.id
            """)
    List<Object[]> exportRows(@Param("linkId") Long linkId, @Param("from") LocalDate from,
                              @Param("to") LocalDate to, Pageable pageable);

    @Modifying
    @Query("delete from ClickEvent c where c.occurredOn < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDate cutoff);
}
