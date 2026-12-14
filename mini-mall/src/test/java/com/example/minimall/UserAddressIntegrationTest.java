package com.example.minimall;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.FileSystemResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.main.banner-mode=off", "app.order.expiration.enabled=false"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserAddressIntegrationTest {
    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder encoder;

    private final JsonMapper json = JsonMapper.builder().build();
    private Long ownerId;
    private Long peerId;
    private HttpClient owner;
    private HttpClient peer;

    @BeforeAll
    void createAddressTable() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
                new FileSystemResource("sql/001_user_address.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        populator.execute(jdbc.getDataSource());
    }

    @BeforeEach
    void createIsolatedUsers() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String ownerName = "addr_owner_" + suffix;
        String peerName = "addr_peer_" + suffix;
        String hash = encoder.encode("AddressTest123!");
        jdbc.update("INSERT INTO app_user(username,password_hash,role) VALUES(?,?,'USER')", ownerName, hash);
        ownerId = jdbc.queryForObject("SELECT id FROM app_user WHERE username=?", Long.class, ownerName);
        jdbc.update("INSERT INTO app_user(username,password_hash,role) VALUES(?,?,'USER')", peerName, hash);
        peerId = jdbc.queryForObject("SELECT id FROM app_user WHERE username=?", Long.class, peerName);
        owner = login(ownerName);
        peer = login(peerName);
    }

    @AfterEach
    void cleanOnlyTestUsers() {
        if (ownerId != null) {
            jdbc.update("DELETE FROM user_address WHERE user_id=?", ownerId);
            jdbc.update("DELETE FROM app_user WHERE id=?", ownerId);
            ownerId = null;
        }
        if (peerId != null) {
            jdbc.update("DELETE FROM user_address WHERE user_id=?", peerId);
            jdbc.update("DELETE FROM app_user WHERE id=?", peerId);
            peerId = null;
        }
    }

    @Test
    void anonymousRequestsRequireLogin() throws Exception {
        HttpClient guest = client();
        assertEquals(401, send(guest, "GET", "/addresses", null).statusCode());
        assertEquals(401, send(guest, "POST", "/addresses", form("Guest")).statusCode());
        assertEquals(401, send(guest, "PUT", "/addresses/999999", form("Guest")).statusCode());
        assertEquals(401, send(guest, "PATCH", "/addresses/999999/default", null).statusCode());
        assertEquals(401, send(guest, "DELETE", "/addresses/999999", null).statusCode());
    }

    @Test
    void supportsCreateEditDefaultSwitchAndDelete() throws Exception {
        assertEquals(0, list(owner).size());
        long first = create(owner, form(" First "));
        JsonNode firstAddress = find(owner, first);
        assertTrue(firstAddress.get("isDefault").asBoolean());
        assertEquals("First", firstAddress.get("receiverName").asText());
        assertFalse(firstAddress.get("createTime").isNull());

        long second = create(owner, form("Second"));
        assertFalse(find(owner, second).get("isDefault").asBoolean());

        Map<String, Object> edited = form("Updated");
        edited.put("detailAddress", "Updated building 20");
        edited.put("isDefault", true);
        assertEquals(204, send(owner, "PUT", "/addresses/" + second, edited).statusCode());
        assertEquals("Updated building 20", find(owner, second).get("detailAddress").asText());
        assertTrue(find(owner, second).get("isDefault").asBoolean());
        assertFalse(find(owner, first).get("isDefault").asBoolean());

        assertEquals(204, send(owner, "PATCH", "/addresses/" + first + "/default", null).statusCode());
        assertTrue(find(owner, first).get("isDefault").asBoolean());
        assertEquals(1, defaults(owner));

        assertEquals(204, send(owner, "DELETE", "/addresses/" + first, null).statusCode());
        assertTrue(find(owner, second).get("isDefault").asBoolean());

        edited.put("isDefault", false);
        assertEquals(204, send(owner, "PUT", "/addresses/" + second, edited).statusCode());
        assertEquals(0, defaults(owner));

        assertEquals(204, send(owner, "PATCH", "/addresses/" + second + "/default", null).statusCode());
        assertEquals(204, send(owner, "DELETE", "/addresses/" + second, null).statusCode());
        assertEquals(0, list(owner).size());
        assertEquals(404, send(owner, "DELETE", "/addresses/" + second, null).statusCode());
    }

    @Test
    void otherUsersCannotReadOrChangeOwnedAddresses() throws Exception {
        long id = create(owner, form("Owner"));
        JsonNode original = find(owner, id);
        assertEquals(0, list(peer).size());

        assertEquals(404, send(peer, "PUT", "/addresses/" + id, form("Intruder")).statusCode());
        assertEquals(404, send(peer, "PATCH", "/addresses/" + id + "/default", null).statusCode());
        assertEquals(404, send(peer, "DELETE", "/addresses/" + id, null).statusCode());
        assertEquals(original, find(owner, id));
        assertEquals(0, list(peer).size());
    }

    @Test
    void rejectsInvalidFieldsWithoutInserting() throws Exception {
        for (String field : new String[]{"receiverName", "receiverPhone", "province", "city", "district", "detailAddress"}) {
            Map<String, Object> invalid = form("Validation");
            invalid.put(field, "   ");
            assertEquals(400, send(owner, "POST", "/addresses", invalid).statusCode(), field);
        }
        Map<String, Object> invalid = form("Validation");
        invalid.put("receiverPhone", "123");
        assertEquals(400, send(owner, "POST", "/addresses", invalid).statusCode());
        invalid = form("x".repeat(51));
        assertEquals(400, send(owner, "POST", "/addresses", invalid).statusCode());
        invalid = form("Validation");
        invalid.put("isDefault", null);
        assertEquals(400, send(owner, "POST", "/addresses", invalid).statusCode());
        assertEquals(0, list(owner).size());
    }

    @Test
    void concurrentCreatesAndDefaultSwitchesKeepOneDefault() throws Exception {
        Map<String, Object> first = form("ConcurrentA");
        first.put("isDefault", true);
        Map<String, Object> second = form("ConcurrentB");
        second.put("isDefault", true);

        CompletableFuture<HttpResponse<String>> a = async("POST", "/addresses", first);
        CompletableFuture<HttpResponse<String>> b = async("POST", "/addresses", second);
        CompletableFuture.allOf(a, b).join();
        assertEquals(201, a.join().statusCode(), a.join().body());
        assertEquals(201, b.join().statusCode(), b.join().body());
        assertEquals(2, list(owner).size());
        assertEquals(1, defaults(owner));

        long firstId = json.readTree(a.join().body()).get("id").asLong();
        long secondId = json.readTree(b.join().body()).get("id").asLong();
        a = async("PATCH", "/addresses/" + firstId + "/default", null);
        b = async("PATCH", "/addresses/" + secondId + "/default", null);
        CompletableFuture.allOf(a, b).join();
        assertEquals(204, a.join().statusCode());
        assertEquals(204, b.join().statusCode());
        assertEquals(1, defaults(owner));
    }

    @Test
    void databaseConstraintAlsoRejectsTwoDefaultsForOneUser() throws Exception {
        create(owner, form("Default"));
        create(owner, form("Other"));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE user_address SET is_default=1 WHERE user_id=?", ownerId));
        assertEquals(1, defaults(owner));
    }

    private Map<String, Object> form(String name) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("receiverName", name);
        data.put("receiverPhone", "13800000001");
        data.put("province", "Test Province");
        data.put("city", "Test City");
        data.put("district", "Test District");
        data.put("detailAddress", "Test street 10");
        data.put("isDefault", false);
        return data;
    }

    private HttpClient client() {
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        return HttpClient.newBuilder().cookieHandler(cookies).connectTimeout(Duration.ofSeconds(10)).build();
    }

    private HttpClient login(String username) throws Exception {
        HttpClient client = client();
        HttpResponse<String> response = send(client, "POST", "/auth/login",
                Map.of("username", username, "password", "AddressTest123!"));
        assertEquals(200, response.statusCode(), "Test account login failed");
        return client;
    }

    private HttpResponse<String> send(HttpClient client, String method, String path, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(20));
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private CompletableFuture<HttpResponse<String>> async(String method, String path, Object body) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return send(owner, method, path, body);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    private long create(HttpClient client, Map<String, Object> form) throws Exception {
        HttpResponse<String> response = send(client, "POST", "/addresses", form);
        assertEquals(201, response.statusCode(), response.body());
        return json.readTree(response.body()).get("id").asLong();
    }

    private JsonNode list(HttpClient client) throws Exception {
        HttpResponse<String> response = send(client, "GET", "/addresses", null);
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private JsonNode find(HttpClient client, long id) throws Exception {
        for (JsonNode address : list(client)) {
            if (address.get("id").asLong() == id) return address;
        }
        fail("Address not returned for owner: " + id);
        return null;
    }

    private int defaults(HttpClient client) throws Exception {
        int count = 0;
        for (JsonNode address : list(client)) {
            if (address.get("isDefault").asBoolean()) count++;
        }
        return count;
    }
}
