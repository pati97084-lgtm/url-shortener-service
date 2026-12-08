package io.github.pati97084.shortener.link;

import io.github.pati97084.shortener.client.ApiClient;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "short_links")
public class ShortLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32, unique = true)
    private String code;

    @Column(name = "target_url", nullable = false, length = 2048)
    private String targetUrl;

    @Column(length = 200)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private ApiClient client;

    @ElementCollection
    @CollectionTable(name = "link_tags", joinColumns = @JoinColumn(name = "link_id"))
    @Column(name = "tag", length = 40)
    private Set<String> tags = new HashSet<>();

    @Column(nullable = false)
    private boolean active;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "max_clicks")
    private Long maxClicks;

    /** Updated with an atomic SQL increment on every redirect, not through this entity. */
    @Column(name = "click_count", nullable = false)
    private long clickCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_clicked_at")
    private Instant lastClickedAt;

    @Version
    private long version;

    protected ShortLink() {
    }

    public ShortLink(String code, String targetUrl, String title, ApiClient client, Instant expiresAt,
                     Long maxClicks, Instant now) {
        this.code = code;
        this.targetUrl = targetUrl;
        this.title = title;
        this.client = client;
        this.expiresAt = expiresAt;
        this.maxClicks = maxClicks;
        this.active = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public LinkStatus statusAt(Instant now) {
        if (!active) {
            return LinkStatus.DISABLED;
        }
        if (expiresAt != null && !now.isBefore(expiresAt)) {
            return LinkStatus.EXPIRED;
        }
        if (maxClicks != null && clickCount >= maxClicks) {
            return LinkStatus.EXHAUSTED;
        }
        return LinkStatus.ACTIVE;
    }

    public void changeTarget(String newTargetUrl, Instant now) {
        this.targetUrl = newTargetUrl;
        this.updatedAt = now;
    }

    public void changeTitle(String newTitle, Instant now) {
        this.title = newTitle;
        this.updatedAt = now;
    }

    public void changeExpiry(Instant newExpiresAt, Instant now) {
        this.expiresAt = newExpiresAt;
        this.updatedAt = now;
    }

    public void changeMaxClicks(Long newMaxClicks, Instant now) {
        this.maxClicks = newMaxClicks;
        this.updatedAt = now;
    }

    public void setActive(boolean newActive, Instant now) {
        this.active = newActive;
        this.updatedAt = now;
    }

    public void replaceTags(Collection<String> newTags, Instant now) {
        tags.clear();
        tags.addAll(newTags);
        this.updatedAt = now;
    }

    public boolean isOwnedBy(Long clientId) {
        return client.getId().equals(clientId);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public String getTitle() {
        return title;
    }

    public ApiClient getClient() {
        return client;
    }

    public Set<String> getTags() {
        return Set.copyOf(tags);
    }

    public boolean isActive() {
        return active;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Long getMaxClicks() {
        return maxClicks;
    }

    public long getClickCount() {
        return clickCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getLastClickedAt() {
        return lastClickedAt;
    }
}
