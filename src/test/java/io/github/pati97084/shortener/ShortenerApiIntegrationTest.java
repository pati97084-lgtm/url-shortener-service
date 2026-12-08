package io.github.pati97084.shortener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
        "shortener.admin-token=test-admin-token",
        "shortener.base-url=https://sho.rt"
})
@AutoConfigureMockMvc
class ShortenerApiIntegrationTest {

    private static final String ADMIN_TOKEN = "test-admin-token";
    private static final String API_KEY = "X-API-Key";
    private static final String CHROME_DESKTOP = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final String IPHONE_SAFARI = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) "
            + "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1";

    @Autowired
    private MockMvc mvc;

    private record TestClient(long id, String apiKey) {
    }

    @Test
    void adminEndpointsRequireTheAdminToken() throws Exception {
        mvc.perform(post("/admin/clients").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/admin/clients").header("X-Admin-Token", "wrong-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Missing or invalid X-Admin-Token header"));
    }

    @Test
    void apiRequiresAValidKey() throws Exception {
        mvc.perform(get("/api/links"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "ApiKey"));

        mvc.perform(get("/api/links").header(API_KEY, "sk_doesnotexist"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid or revoked API key"));
    }

    @Test
    void shortensFollowsAndCountsClicks() throws Exception {
        TestClient client = createClient("Docs team", null);

        String response = createLink(client, """
                {"url": "https://example.com/docs/getting-started", "title": "Getting started"}
                """)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith("/api/links/")))
                .andExpect(jsonPath("$.shortUrl").value(startsWith("https://sho.rt/")))
                .andExpect(jsonPath("$.title").value("Getting started"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.clickCount").value(0))
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(response, "$.code");
        assertThat(code).matches("[0-9A-Za-z]{7}");

        mvc.perform(get("/" + code).header(HttpHeaders.USER_AGENT, CHROME_DESKTOP))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/docs/getting-started"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));

        mvc.perform(get("/api/links/" + code).header(API_KEY, client.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clickCount").value(1))
                .andExpect(jsonPath("$.lastClickedAt").value(notNullValue()));
    }

    @Test
    void customAliasesMustBeValidFreeAndNotReserved() throws Exception {
        TestClient client = createClient("Campaigns", null);

        createLink(client, "{\"url\": \"https://example.com/launch\", \"alias\": \"launch-2027\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("launch-2027"))
                .andExpect(jsonPath("$.shortUrl").value("https://sho.rt/launch-2027"));

        createLink(client, "{\"url\": \"https://example.com/other\", \"alias\": \"launch-2027\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("alias 'launch-2027' is already taken"));

        createLink(client, "{\"url\": \"https://example.com/other\", \"alias\": \"Admin\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("alias 'Admin' is reserved"));

        createLink(client, "{\"url\": \"https://example.com/other\", \"alias\": \"no spaces\"}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsInvalidDestinationsAndRequests() throws Exception {
        TestClient client = createClient("Validation", null);

        createLink(client, "{\"url\": \"ftp://files.example.com/report.pdf\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Only http and https URLs can be shortened"));

        createLink(client, "{\"url\": \"https://sho.rt/abc1234\"}")
                .andExpect(status().isUnprocessableEntity());

        createLink(client, "{\"title\": \"No destination\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.url").exists());

        createLink(client, "{\"url\": \"https://example.com\", \"expiresAt\": \"2020-01-01T00:00:00Z\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("expiresAt must be in the future"));

        createLink(client, "{\"url\": \"https://example.com\", \"maxClicks\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.maxClicks").exists());
    }

    @Test
    void stopsRedirectingOnceTheClickLimitIsReached() throws Exception {
        TestClient client = createClient("One-time links", null);
        String code = codeOf(createLink(client, "{\"url\": \"https://example.com/invite\", \"maxClicks\": 2}"));

        mvc.perform(get("/" + code)).andExpect(status().isFound());
        mvc.perform(get("/" + code)).andExpect(status().isFound());
        mvc.perform(get("/" + code))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.title").value("Link no longer available"))
                .andExpect(jsonPath("$.detail").value("This link has reached its click limit"));

        mvc.perform(get("/api/links/" + code).header(API_KEY, client.apiKey()))
                .andExpect(jsonPath("$.status").value("EXHAUSTED"))
                .andExpect(jsonPath("$.clickCount").value(2));

        mvc.perform(patch("/api/links/" + code).header(API_KEY, client.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"removeClickLimit\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get("/" + code)).andExpect(status().isFound());
    }

    @Test
    void disabledLinksAreGoneAndUnknownCodesAreNotFound() throws Exception {
        TestClient client = createClient("Toggles", null);
        String code = codeOf(createLink(client, "{\"url\": \"https://example.com/v1\"}"));

        patchLink(client, code, "{\"active\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));
        mvc.perform(get("/" + code))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.detail").value("This link has been disabled"));

        patchLink(client, code, "{\"active\": true, \"url\": \"https://example.com/v2\"}")
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.targetUrl").value("https://example.com/v2"));
        mvc.perform(get("/" + code))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/v2"));

        patchLink(client, code, "{\"removeExpiry\": true, \"expiresAt\": \"2099-01-01T00:00:00Z\"}")
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(get("/nosuchcode1")).andExpect(status().isNotFound());
    }

    @Test
    void reportsClickStatistics() throws Exception {
        TestClient client = createClient("Analytics", null);
        createLink(client, "{\"url\": \"https://example.com/pricing\", \"alias\": \"stats-demo\"}")
                .andExpect(status().isCreated());

        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/stats-demo")
                            .header(HttpHeaders.USER_AGENT, CHROME_DESKTOP)
                            .header(HttpHeaders.REFERER, "https://www.google.com/search?q=pricing"))
                    .andExpect(status().isFound());
        }
        mvc.perform(get("/stats-demo").header(HttpHeaders.USER_AGENT, IPHONE_SAFARI).header("CF-IPCountry", "DE"))
                .andExpect(status().isFound());

        mvc.perform(get("/api/links/stats-demo/stats").param("days", "7").header(API_KEY, client.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClicks").value(3))
                .andExpect(jsonPath("$.clicksInPeriod").value(3))
                .andExpect(jsonPath("$.daily", hasSize(7)))
                .andExpect(jsonPath("$.daily[6].clicks").value(3))
                .andExpect(jsonPath("$.referrers[0].key").value("google.com"))
                .andExpect(jsonPath("$.referrers[0].clicks").value(2))
                .andExpect(jsonPath("$.referrers[1].key").value("direct"))
                .andExpect(jsonPath("$.browsers[0].key").value("CHROME"))
                .andExpect(jsonPath("$.browsers[1].key").value("SAFARI"))
                .andExpect(jsonPath("$.devices[0].key").value("DESKTOP"))
                .andExpect(jsonPath("$.devices[1].key").value("MOBILE"))
                .andExpect(jsonPath("$.countries[0].key").value("unknown"))
                .andExpect(jsonPath("$.countries[1].key").value("DE"));

        mvc.perform(get("/api/links/stats-demo/stats").param("days", "0").header(API_KEY, client.apiKey()))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void linksAreVisibleOnlyToTheirOwner() throws Exception {
        TestClient owner = createClient("Owner", null);
        TestClient other = createClient("Other", null);
        createLink(owner, "{\"url\": \"https://example.com/private\", \"alias\": \"owner-only\"}")
                .andExpect(status().isCreated());

        mvc.perform(get("/api/links/owner-only").header(API_KEY, other.apiKey()))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/links/owner-only").header(API_KEY, other.apiKey()))
                .andExpect(status().isNotFound());
        patchLink(other, "owner-only", "{\"active\": false}")
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/links").header(API_KEY, other.apiKey()))
                .andExpect(jsonPath("$.totalElements").value(0));

        mvc.perform(get("/api/links").param("q", "OWNER").header(API_KEY, owner.apiKey()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].code").value("owner-only"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"));
    }

    @Test
    void enforcesThePerClientRateLimit() throws Exception {
        TestClient client = createClient("Rate limited", 3);

        for (String expectedRemaining : new String[] {"2", "1", "0"}) {
            mvc.perform(get("/api/links").header(API_KEY, client.apiKey()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-RateLimit-Limit", "3"))
                    .andExpect(header().string("X-RateLimit-Remaining", expectedRemaining));
        }

        mvc.perform(get("/api/links").header(API_KEY, client.apiKey()))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.title").value("Too many requests"));
    }

    @Test
    void revokedKeysStopWorking() throws Exception {
        TestClient client = createClient("Temporary", null);
        mvc.perform(get("/api/links").header(API_KEY, client.apiKey())).andExpect(status().isOk());

        mvc.perform(post("/admin/clients/{id}/revoke", client.id()).header("X-Admin-Token", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.revokedAt").value(notNullValue()));

        mvc.perform(get("/api/links").header(API_KEY, client.apiKey()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deletingALinkRemovesItAndItsClicks() throws Exception {
        TestClient client = createClient("Cleanup", null);
        createLink(client, "{\"url\": \"https://example.com/temp\", \"alias\": \"short-lived\"}")
                .andExpect(status().isCreated());
        mvc.perform(get("/short-lived")).andExpect(status().isFound());

        mvc.perform(delete("/api/links/short-lived").header(API_KEY, client.apiKey()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/short-lived")).andExpect(status().isNotFound());
        mvc.perform(get("/api/links/short-lived").header(API_KEY, client.apiKey()))
                .andExpect(status().isNotFound());
    }

    @Test
    void bulkImportReportsFailuresPerItem() throws Exception {
        TestClient client = createClient("Importer", null);

        mvc.perform(post("/api/links/bulk").header(API_KEY, client.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"links": [
                                  {"url": "https://example.com/a", "alias": "bulk-a"},
                                  {"url": "ftp://example.com/b"},
                                  {"url": "https://example.com/c", "alias": "bulk-a"},
                                  {"url": "https://example.com/d"}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.failed").value(2))
                .andExpect(jsonPath("$.results[0].link.code").value("bulk-a"))
                .andExpect(jsonPath("$.results[1].error").value("Only http and https URLs can be shortened"))
                .andExpect(jsonPath("$.results[2].error").value("alias 'bulk-a' is already taken"))
                .andExpect(jsonPath("$.results[3].link.targetUrl").value("https://example.com/d"));

        mvc.perform(get("/api/links").header(API_KEY, client.apiKey()))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    private TestClient createClient(String name, Integer rateLimitPerMinute) throws Exception {
        String body = rateLimitPerMinute == null
                ? "{\"name\": \"%s\"}".formatted(name)
                : "{\"name\": \"%s\", \"rateLimitPerMinute\": %d}".formatted(name, rateLimitPerMinute);
        String response = mvc.perform(post("/admin/clients")
                        .header("X-Admin-Token", ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apiKey").value(startsWith("sk_")))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        String apiKey = JsonPath.read(response, "$.apiKey");
        return new TestClient(id.longValue(), apiKey);
    }

    private ResultActions createLink(TestClient client, String json) throws Exception {
        return mvc.perform(post("/api/links")
                .header(API_KEY, client.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions patchLink(TestClient client, String code, String json) throws Exception {
        return mvc.perform(patch("/api/links/" + code)
                .header(API_KEY, client.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String codeOf(ResultActions created) throws Exception {
        String response = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.code");
    }
}
