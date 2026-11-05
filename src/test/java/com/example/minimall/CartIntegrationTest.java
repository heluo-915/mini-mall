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

import java.math.BigDecimal;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.*;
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
class CartIntegrationTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    private final JsonMapper json = JsonMapper.builder().build();

    private Long ownerId;
    private Long peerId;
    private Long firstProductId;
    private Long secondProductId;
    private HttpClient owner;
    private HttpClient peer;

    @BeforeAll
    void createCartTable() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
                new FileSystemResource("sql/002_cart_item.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        populator.execute(jdbc.getDataSource());
    }

    @BeforeEach
    void createIsolatedData() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String ownerName = "cart_owner_" + suffix;
        String peerName = "cart_peer_" + suffix;
        String hash = encoder.encode("CartTest123!");
        jdbc.update("INSERT INTO app_user(username,password_hash,role) VALUES(?,?,'USER')", ownerName, hash);
        ownerId = jdbc.queryForObject("SELECT id FROM app_user WHERE username=?", Long.class, ownerName);
        jdbc.update("INSERT INTO app_user(username,password_hash,role) VALUES(?,?,'USER')", peerName, hash);
        peerId = jdbc.queryForObject("SELECT id FROM app_user WHERE username=?", Long.class, peerName);
        firstProductId = createProduct("CartTest-" + suffix + "-A", "100.00", 10);
        secondProductId = createProduct("CartTest-" + suffix + "-B", "80.00", 20);
        owner = login(ownerName);
        peer = login(peerName);
    }

    @AfterEach
    void cleanOnlyTestData() {
        if (ownerId != null) {
            jdbc.update("DELETE FROM cart_item WHERE user_id=?", ownerId);
            jdbc.update("DELETE FROM app_user WHERE id=?", ownerId);
            ownerId = null;
        }
        if (peerId != null) {
            jdbc.update("DELETE FROM cart_item WHERE user_id=?", peerId);
            jdbc.update("DELETE FROM app_user WHERE id=?", peerId);
            peerId = null;
        }
        if (firstProductId != null) {
            jdbc.update("DELETE FROM product WHERE id=?", firstProductId);
            firstProductId = null;
        }
        if (secondProductId != null) {
            jdbc.update("DELETE FROM product WHERE id=?", secondProductId);
            secondProductId = null;
        }
    }

    @Test
    void anonymousRequestsRequireLogin() throws Exception {
        HttpClient guest = client();
        assertEquals(401, send(guest, "GET", "/cart", null).statusCode());
        assertEquals(401, send(guest, "POST", "/cart/items", addBody(firstProductId, 1)).statusCode());
        assertEquals(401, send(guest, "PUT", "/cart/items/1/quantity", Map.of("quantity", 1)).statusCode());
        assertEquals(401, send(guest, "PATCH", "/cart/items/1/checked", Map.of("checked", false)).statusCode());
        assertEquals(401, send(guest, "PATCH", "/cart/checked", Map.of("checked", false)).statusCode());
        assertEquals(401, send(guest, "DELETE", "/cart/items/1", null).statusCode());
    }

    @Test
    void mergesQuantityAndSupportsCheckingEditingAndRemovalWithoutDeductingStock() throws Exception {
        assertEquals(0, cart(owner).get("items").size());
        long id = add(owner, firstProductId, 2);
        assertEquals(id, add(owner, firstProductId, 3));
        JsonNode cart = cart(owner);
        assertEquals(1, cart.get("items").size());
        assertEquals(5, find(cart, id).get("quantity").asInt());
        amountEquals("500.00", cart.get("checkedAmount"));
        assertStock(firstProductId, 10);

        assertEquals(204, send(owner, "PUT", "/cart/items/" + id + "/quantity", Map.of("quantity", 7)).statusCode());
        amountEquals("700.00", cart(owner).get("checkedAmount"));
        assertEquals(204, send(owner, "PATCH", "/cart/items/" + id + "/checked", Map.of("checked", false)).statusCode());
        assertFalse(find(cart(owner), id).get("checked").asBoolean());
        amountEquals("0.00", cart(owner).get("checkedAmount"));

        long other = add(owner, secondProductId, 2);
        assertEquals(204, send(owner, "PATCH", "/cart/checked", Map.of("checked", true)).statusCode());
        assertEquals(2, cart(owner).get("checkedItemCount").asInt());
        amountEquals("860.00", cart(owner).get("checkedAmount"));
        assertEquals(204, send(owner, "PATCH", "/cart/checked", Map.of("checked", false)).statusCode());
        assertEquals(0, cart(owner).get("checkedItemCount").asInt());

        assertEquals(204, send(owner, "DELETE", "/cart/items/" + id, null).statusCode());
        assertEquals(1, cart(owner).get("items").size());
        assertEquals(other, cart(owner).get("items").get(0).get("id").asLong());
        assertStock(firstProductId, 10);
        assertStock(secondProductId, 20);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?", Integer.class, ownerId));
    }

    @Test
    void priceChangesAreReflectedBothUpwardAndDownward() throws Exception {
        long id = add(owner, firstProductId, 2);
        amountEquals("200.00", cart(owner).get("checkedAmount"));
        jdbc.update("UPDATE product SET price=120.00 WHERE id=?", firstProductId);
        JsonNode raised = cart(owner);
        amountEquals("120.00", find(raised, id).get("productPrice"));
        amountEquals("240.00", raised.get("checkedAmount"));
        jdbc.update("UPDATE product SET price=80.00 WHERE id=?", firstProductId);
        amountEquals("160.00", cart(owner).get("checkedAmount"));
        assertStock(firstProductId, 10);
    }

    @Test
    void unavailableAndDeletedProductsRemainRemovableAndAreExcludedFromAmount() throws Exception {
        long first = add(owner, firstProductId, 2);
        long second = add(owner, secondProductId, 2);
        jdbc.update("UPDATE product SET status=0 WHERE id=?", firstProductId);
        JsonNode cart = cart(owner);
        assertFalse(find(cart, first).get("available").asBoolean());
        assertEquals(1, cart.get("invalidCheckedCount").asInt());
        assertFalse(cart.get("checkoutReady").asBoolean());
        amountEquals("160.00", cart.get("checkedAmount"));
        assertEquals(409, send(owner, "POST", "/cart/items", addBody(firstProductId, 1)).statusCode());
        assertEquals(409, send(owner, "PUT", "/cart/items/" + first + "/quantity", Map.of("quantity", 1)).statusCode());
        assertEquals(204, send(owner, "PATCH", "/cart/items/" + first + "/checked", Map.of("checked", false)).statusCode());
        assertEquals(409, send(owner, "PATCH", "/cart/items/" + first + "/checked", Map.of("checked", true)).statusCode());
        assertEquals(204, send(owner, "PATCH", "/cart/checked", Map.of("checked", true)).statusCode());
        assertFalse(find(cart(owner), first).get("checked").asBoolean());
        assertTrue(find(cart(owner), second).get("checked").asBoolean());

        jdbc.update("DELETE FROM product WHERE id=?", firstProductId);
        assertEquals("商品不存在", find(cart(owner), first).get("unavailableReason").asText());
        assertEquals(204, send(owner, "DELETE", "/cart/items/" + first, null).statusCode());
        assertEquals(1, cart(owner).get("items").size());
    }

    @Test
    void stockReductionIsDetectedAndQuantityCanBeReduced() throws Exception {
        long id = add(owner, firstProductId, 8);
        jdbc.update("UPDATE product SET stock=2 WHERE id=?", firstProductId);
        assertFalse(find(cart(owner), id).get("available").asBoolean());
        amountEquals("0.00", cart(owner).get("checkedAmount"));
        assertEquals(204, send(owner, "PUT", "/cart/items/" + id + "/quantity", Map.of("quantity", 2)).statusCode());
        assertTrue(find(cart(owner), id).get("available").asBoolean());
        amountEquals("200.00", cart(owner).get("checkedAmount"));
        assertEquals(409, send(owner, "POST", "/cart/items", addBody(firstProductId, 1)).statusCode());
        assertEquals(2, find(cart(owner), id).get("quantity").asInt());
        assertStock(firstProductId, 2);
    }

    @Test
    void rejectsInvalidQuantitiesAndMissingProductsWithoutMutation() throws Exception {
        for (Object quantity : new Object[]{0, -1, 1000, new BigDecimal("1.5"), "abc"}) {
            assertEquals(400, send(owner, "POST", "/cart/items", addBody(firstProductId, quantity)).statusCode());
        }
        assertEquals(400, send(owner, "POST", "/cart/items", addBody(firstProductId, null)).statusCode());
        assertEquals(400, send(owner, "POST", "/cart/items", addBody(0L, 1)).statusCode());
        assertEquals(404, send(owner, "POST", "/cart/items", addBody(Long.MAX_VALUE, 1)).statusCode());
        assertEquals(0, cart(owner).get("items").size());

        long id = add(owner, firstProductId, 1);
        assertEquals(400, send(owner, "PUT", "/cart/items/" + id + "/quantity",
                Map.of("quantity", new BigDecimal("1.5"))).statusCode());
        Map<String, Object> invalidChecked = new LinkedHashMap<>();
        invalidChecked.put("checked", null);
        assertEquals(400, send(owner, "PATCH", "/cart/items/" + id + "/checked", invalidChecked).statusCode());
        assertEquals(1, find(cart(owner), id).get("quantity").asInt());
        assertStock(firstProductId, 10);
    }

    @Test
    void mergedQuantityCannotOverflowLimit() throws Exception {
        jdbc.update("UPDATE product SET stock=2000 WHERE id=?", firstProductId);
        long id = add(owner, firstProductId, 999);
        assertEquals(409, send(owner, "POST", "/cart/items", addBody(firstProductId, 1)).statusCode());
        assertEquals(999, find(cart(owner), id).get("quantity").asInt());
        assertStock(firstProductId, 2000);
    }

    @Test
    void cartItemsArePrivateToTheirOwner() throws Exception {
        long id = add(owner, firstProductId, 1);
        long peerItem = add(peer, secondProductId, 1);
        JsonNode original = find(cart(owner), id);
        assertEquals(1, cart(peer).get("items").size());
        assertEquals(peerItem, cart(peer).get("items").get(0).get("id").asLong());
        assertEquals(404, send(peer, "PUT", "/cart/items/" + id + "/quantity", Map.of("quantity", 2)).statusCode());
        assertEquals(404, send(peer, "PATCH", "/cart/items/" + id + "/checked", Map.of("checked", false)).statusCode());
        assertEquals(404, send(peer, "DELETE", "/cart/items/" + id, null).statusCode());
        assertEquals(204, send(peer, "PATCH", "/cart/checked", Map.of("checked", false)).statusCode());
        assertEquals(original, find(cart(owner), id));
    }

    @Test
    void concurrentAddsMergeWithoutDuplicateRowsOrLostQuantity() throws Exception {
        CompletableFuture<HttpResponse<String>> a = asyncAdd(2);
        CompletableFuture<HttpResponse<String>> b = asyncAdd(3);
        CompletableFuture.allOf(a, b).join();
        assertEquals(200, a.join().statusCode(), a.join().body());
        assertEquals(200, b.join().statusCode(), b.join().body());
        JsonNode cart = cart(owner);
        assertEquals(1, cart.get("items").size());
        assertEquals(5, cart.get("items").get(0).get("quantity").asInt());

        // 购物车不占库存：另一个用户仍可加入全部10件。
        add(peer, firstProductId, 10);
        assertStock(firstProductId, 10);
    }

    @Test
    void databaseRejectsDuplicateProductRowsForSameUser() throws Exception {
        add(owner, firstProductId, 1);
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO cart_item(user_id,product_id,quantity) VALUES(?,?,1)", ownerId, firstProductId));
        assertEquals(1, cart(owner).get("items").size());
    }

    private Long createProduct(String name, String price, int stock) {
        jdbc.update("INSERT INTO product(name,price,stock,status) VALUES(?,?,?,1)", name, new BigDecimal(price), stock);
        return jdbc.queryForObject("SELECT id FROM product WHERE name=?", Long.class, name);
    }

    private HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .connectTimeout(Duration.ofSeconds(10)).build();
    }

    private HttpClient login(String username) throws Exception {
        HttpClient client = client();
        assertEquals(200, send(client, "POST", "/auth/login",
                Map.of("username", username, "password", "CartTest123!")).statusCode());
        return client;
    }

    private HttpResponse<String> send(HttpClient client, String method, String path, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(20));
        if (body == null) request.method(method, HttpRequest.BodyPublishers.noBody());
        else request.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private Map<String, Object> addBody(Long productId, Object quantity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        return body;
    }

    private long add(HttpClient client, Long productId, int quantity) throws Exception {
        HttpResponse<String> response = send(client, "POST", "/cart/items", addBody(productId, quantity));
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body()).get("id").asLong();
    }

    private JsonNode cart(HttpClient client) throws Exception {
        HttpResponse<String> response = send(client, "GET", "/cart", null);
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private JsonNode find(JsonNode cart, long id) {
        for (JsonNode item : cart.get("items")) {
            if (item.get("id").asLong() == id) return item;
        }
        fail("Cart item not returned for owner: " + id);
        return null;
    }

    private CompletableFuture<HttpResponse<String>> asyncAdd(int quantity) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return send(owner, "POST", "/cart/items", addBody(firstProductId, quantity));
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    private void amountEquals(String expected, JsonNode actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(actual.asText())));
    }

    private void assertStock(Long productId, int expected) {
        assertEquals(expected, jdbc.queryForObject("SELECT stock FROM product WHERE id=?", Integer.class, productId));
    }
}
