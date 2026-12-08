package io.github.pati97084.shortener.click;

import io.github.pati97084.shortener.link.ShortLink;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * One redirect. Only coarse, non-identifying data is kept: no IP addresses or full
 * user-agent strings, just what is needed for aggregate statistics.
 */
@Entity
@Table(name = "click_events")
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "link_id", nullable = false)
    private ShortLink link;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    /** UTC day of the click, stored separately so daily charts are a simple GROUP BY. */
    @Column(name = "occurred_on", nullable = false)
    private LocalDate occurredOn;

    @Column(name = "referrer_host", length = 255)
    private String referrerHost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Browser browser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeviceType device;

    @Column(name = "country_code", length = 2)
    private String countryCode;

    protected ClickEvent() {
    }

    public ClickEvent(ShortLink link, Instant occurredAt, String referrerHost, Browser browser,
                      DeviceType device, String countryCode) {
        this.link = link;
        this.occurredAt = occurredAt;
        this.occurredOn = LocalDate.ofInstant(occurredAt, ZoneOffset.UTC);
        this.referrerHost = referrerHost;
        this.browser = browser;
        this.device = device;
        this.countryCode = countryCode;
    }

    public Long getId() {
        return id;
    }

    public ShortLink getLink() {
        return link;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public LocalDate getOccurredOn() {
        return occurredOn;
    }

    public String getReferrerHost() {
        return referrerHost;
    }

    public Browser getBrowser() {
        return browser;
    }

    public DeviceType getDevice() {
        return device;
    }

    public String getCountryCode() {
        return countryCode;
    }
}
