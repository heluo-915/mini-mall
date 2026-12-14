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
class MultiProductOrderIntegrationTest {
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.mapper.OrderDetailMapper detailMapper;
    private Long addressId;
    private Long peerAddressId;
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
                new FileSystemResource("sql/001_user_address.sql"),
                new FileSystemResource("sql/002_cart_item.sql"),
                new FileSystemResource("sql/003_multi_product_orders.sql"),
                new FileSystemResource("sql/004_payment.sql"),
                new FileSystemResource("sql/005_refund.sql"),
                new FileSystemResource("sql/006_order_expiration.sql"));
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
        addressId=createAddress(ownerId,"原收件人");
        peerAddressId=createAddress(peerId,"其他收件人");
    }

    @AfterEach
    void cleanOnlyTestData() {
        org.mockito.Mockito.reset(detailMapper);
        for(Long user: new Long[]{ownerId,peerId}) if(user!=null) {
            jdbc.update("DELETE FROM order_shipping_address WHERE order_id IN (SELECT id FROM orders WHERE user_id=?)",user);
            jdbc.update("DELETE FROM order_item WHERE order_id IN (SELECT id FROM orders WHERE user_id=?)",user);
            jdbc.update("DELETE FROM orders WHERE user_id=?",user);
            jdbc.update("DELETE FROM user_address WHERE user_id=?",user);
        }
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
    void checkoutSnapshotsAllItemsAndAddressAndOnlyClearsSelected() throws Exception {
        add(owner,firstProductId,2); add(owner,secondProductId,3);
        long retained=createProduct("Retained-"+UUID.randomUUID(),"5.00",5);
        try {
            long row=add(owner,retained,1);
            assertEquals(204,send(owner,"PATCH","/cart/items/"+row+"/checked",Map.of("checked",false)).statusCode());
            jdbc.update("UPDATE product SET price=120 WHERE id=?",firstProductId);
            String no=checkout(owner,addressId);
            JsonNode order=order(owner,no); assertEquals(2,order.get("items").size());
            amountEquals("480.00",order.get("totalAmount"));
            assertStock(firstProductId,8); assertStock(secondProductId,17);
            assertEquals(1,cart(owner).get("items").size());
            assertEquals(retained,cart(owner).get("items").get(0).get("productId").asLong());
            jdbc.update("UPDATE product SET name='Changed',price=1 WHERE id=?",firstProductId);
            assertEquals(204,send(owner,"PUT","/addresses/"+addressId,addressBody("新收件人")).statusCode());
            assertEquals(204,send(owner,"DELETE","/addresses/"+addressId,null).statusCode());
            JsonNode snapshot=order(owner,no);
            assertEquals("原收件人",snapshot.get("shippingAddress").get("receiverName").asText());
            assertEquals("测试路1号",snapshot.get("shippingAddress").get("detailAddress").asText());
            assertTrue(snapshot.get("items").get(0).get("productName").asText().startsWith("CartTest-"));
            amountEquals("120.00",snapshot.get("items").get(0).get("productPrice"));
            JsonNode page=json.readTree(send(owner,"GET","/orders/my",null).body());
            assertEquals(2,page.get("records").get(0).get("items").size());
        } finally {
            jdbc.update("DELETE FROM cart_item WHERE product_id=?",retained);
            jdbc.update("DELETE FROM product WHERE id=?",retained);
        }
    }

    @Test
    void unavailableSelectionFailsAsWholeAndKeepsCartAndStock() throws Exception {
        add(owner,firstProductId,2); add(owner,secondProductId,3);
        jdbc.update("UPDATE product SET stock=1 WHERE id=?",secondProductId);
        assertEquals(409,send(owner,"POST","/orders/checkout",Map.of("addressId",addressId)).statusCode());
        assertStock(firstProductId,10); assertStock(secondProductId,1);
        assertEquals(2,cart(owner).get("items").size()); assertOrderCount(0);
        jdbc.update("UPDATE product SET stock=20,status=0 WHERE id=?",secondProductId);
        assertEquals(409,send(owner,"POST","/orders/checkout",Map.of("addressId",addressId)).statusCode());
        assertStock(firstProductId,10); assertOrderCount(0);
    }

    @Test
    void failureAfterInventoryAndOrderWritesRollsEverythingBack() throws Exception {
        add(owner,firstProductId,2); add(owner,secondProductId,3);
        org.mockito.Mockito.doThrow(new IllegalStateException("Injected snapshot persistence failure"))
            .when(detailMapper).insertAddress(org.mockito.ArgumentMatchers.any());
        assertEquals(500,send(owner,"POST","/orders/checkout",Map.of("addressId",addressId)).statusCode());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        assertEquals(2,cart(owner).get("items").size()); assertOrderCount(0);
    }

    @Test
    void cancelRestoresEveryLineOnlyOnceAndChecksOwner() throws Exception {
        add(owner,firstProductId,2); add(owner,secondProductId,3);
        String no=checkout(owner,addressId);
        assertEquals(403,send(peer,"GET","/orders/"+no,null).statusCode());
        assertEquals(403,send(peer,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertEquals(204,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        assertEquals(409,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        assertEquals(1,order(owner,no).get("orderStatus").asInt());
    }

    @Test
    void rejectsAnonymousForeignAddressMissingAddressAndEmptySelection() throws Exception {
        assertEquals(401,send(client(),"POST","/orders/checkout",Map.of("addressId",addressId)).statusCode());
        add(owner,firstProductId,1);
        assertEquals(404,send(owner,"POST","/orders/checkout",Map.of("addressId",peerAddressId)).statusCode());
        assertEquals(400,send(owner,"POST","/orders/checkout",Map.of()).statusCode());
        assertEquals(400,send(owner,"POST","/orders/checkout",Map.of("addressId",0)).statusCode());
        assertEquals(204,send(owner,"PATCH","/cart/checked",Map.of("checked",false)).statusCode());
        assertEquals(400,send(owner,"POST","/orders/checkout",Map.of("addressId",addressId)).statusCode());
        assertStock(firstProductId,10); assertOrderCount(0);
    }

    @Test
    void concurrentBuyersCannotOversellAndLoserKeepsSelection() throws Exception {
        add(owner,firstProductId,8); add(peer,firstProductId,8);
        var first=asyncCheckout(owner,addressId); var second=asyncCheckout(peer,peerAddressId);
        int a=first.get().statusCode(), b=second.get().statusCode();
        assertTrue((a==201&&b==409)||(a==409&&b==201),a+","+b);
        assertStock(firstProductId,2);
        assertEquals(0,cart(a==201?owner:peer).get("items").size());
        assertEquals(1,cart(a==409?owner:peer).get("items").size());
    }

    @Test
    void repeatedConcurrentCheckoutCreatesOnlyOneOrder() throws Exception {
        add(owner,firstProductId,2); add(owner,secondProductId,3);
        var first=asyncCheckout(owner,addressId); var second=asyncCheckout(owner,addressId);
        int a=first.get().statusCode(),b=second.get().statusCode();
        assertTrue((a==201&&b==400)||(a==400&&b==201),a+","+b);
        assertOrderCount(1); assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void legacyOrdersStillHaveOneLineAndCanBeCancelled() throws Exception {
        String no=UUID.randomUUID().toString().replace("-", "");
        jdbc.update("INSERT INTO orders(order_no,user_id,product_id,product_name,product_price,buy_num,total_amount,order_status) VALUES(?,?,?,'历史商品',100,2,200,0)",no,ownerId,firstProductId);
        jdbc.update("UPDATE product SET stock=8 WHERE id=?",firstProductId);
        JsonNode historical=order(owner,no);
        assertEquals(1,historical.get("items").size());
        assertTrue(historical.get("shippingAddress").isNull());
        assertEquals(204,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertStock(firstProductId,10);
    }

    @Test
    void rejectsTotalOutsideDatabaseRangeWithoutChangingInventory() throws Exception {
        add(owner,firstProductId,2);
        jdbc.update("UPDATE product SET price=99999999.99 WHERE id=?",firstProductId);
        assertEquals(409,send(owner,"POST","/orders/checkout",Map.of("addressId",addressId)).statusCode());
        assertStock(firstProductId,10); assertOrderCount(0);
        assertEquals(1,cart(owner).get("items").size());
    }

    private Long createAddress(Long user,String name) {
        jdbc.update("INSERT INTO user_address(user_id,receiver_name,receiver_phone,province,city,district,detail_address,is_default) VALUES(?,?,'13800138000','广东省','深圳市','南山区','测试路1号',1)",user,name);
        return jdbc.queryForObject("SELECT id FROM user_address WHERE user_id=?",Long.class,user);
    }
    private Map<String,Object> addressBody(String name) {
        return Map.of("receiverName",name,"receiverPhone","13800138000","province","广东省","city","深圳市","district","南山区","detailAddress","新地址2号","isDefault",true);
    }
    private String checkout(HttpClient user,Long address) throws Exception {
        var response=send(user,"POST","/orders/checkout",Map.of("addressId",address));
        assertEquals(201,response.statusCode(),response.body());
        return json.readTree(response.body()).get("orderNo").asText();
    }
    private JsonNode order(HttpClient user,String no) throws Exception {
        var response=send(user,"GET","/orders/"+no,null);
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private void assertOrderCount(int count) {
        assertEquals(count,jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,ownerId));
    }
    private CompletableFuture<HttpResponse<String>> asyncCheckout(HttpClient user,Long address) {
        return CompletableFuture.supplyAsync(() -> {
            try { return send(user,"POST","/orders/checkout",Map.of("addressId",address)); }
            catch(Exception e) { throw new RuntimeException(e); }
        });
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
