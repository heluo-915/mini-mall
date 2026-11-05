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
class PaymentIntegrationTest {
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.payment.MockPaymentGateway gateway;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.mapper.OrderMapper orderMapper;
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
        org.mockito.Mockito.reset(gateway,orderMapper);
        for(Long user: new Long[]{ownerId,peerId}) if(user!=null) {
            jdbc.update("DELETE FROM payment WHERE order_id IN (SELECT id FROM orders WHERE user_id=?)",user);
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
    void successfulPaymentUsesOrderSnapshotAndDoesNotDeductStockAgain() throws Exception {
        String no=newOrder();
        jdbc.update("UPDATE product SET price=200 WHERE id=?",firstProductId);
        var response=send(owner,"POST",payPath(no),Map.of("outcome","SUCCESS","amount","0.01","orderStatus",2));
        assertEquals(200,response.statusCode(),response.body());
        JsonNode payment=json.readTree(response.body());
        assertEquals("SUCCEEDED",payment.get("status").asText());
        assertEquals("MOCK",payment.get("channel").asText());
        amountEquals("440.00",payment.get("amount"));
        assertFalse(payment.get("paymentNo").asText().isBlank());
        assertTrue(payment.get("channelTradeNo").asText().startsWith("MOCK_"));
        assertFalse(payment.get("paidTime").isNull());
        assertFalse(payment.get("createTime").isNull());
        JsonNode paid=order(owner,no);
        assertEquals(2,paid.get("orderStatus").asInt());
        assertEquals(payment.get("paymentNo").asText(),paid.get("payment").get("paymentNo").asText());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
        JsonNode page=json.readTree(send(owner,"GET","/orders/my",null).body());
        assertEquals(2,page.get("records").get(0).get("orderStatus").asInt());
        assertEquals(409,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void failureIsRecordedAndRetryCreatesOneSuccessfulPayment() throws Exception {
        String no=newOrder();
        JsonNode failed=pay(no,"FAILURE");
        assertEquals("FAILED",failed.get("status").asText());
        assertTrue(failed.get("paidTime").isNull());
        assertTrue(failed.get("channelTradeNo").isNull());
        assertEquals(0,order(owner,no).get("orderStatus").asInt());
        JsonNode succeeded=pay(no,"SUCCESS");
        assertNotEquals(failed.get("paymentNo").asText(),succeeded.get("paymentNo").asText());
        JsonNode history=history(owner,no);
        assertEquals(2,history.size());
        assertEquals("SUCCEEDED",history.get(0).get("status").asText());
        assertEquals("FAILED",history.get(1).get("status").asText());
        assertEquals(2,order(owner,no).get("orderStatus").asInt());
    }

    @Test
    void requiresAuthenticationOwnershipAndExistingOrder() throws Exception {
        String no=newOrder();
        assertEquals(401,send(client(),"POST",payPath(no),Map.of()).statusCode());
        assertEquals(401,send(client(),"GET",historyPath(no),null).statusCode());
        assertEquals(403,send(peer,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(403,send(peer,"GET",historyPath(no),null).statusCode());
        assertEquals(404,send(owner,"POST",payPath("missing"),Map.of()).statusCode());
        assertEquals(404,send(owner,"GET",historyPath("missing"),null).statusCode());
        assertEquals(0,history(owner,no).size());
        assertEquals(0,order(owner,no).get("orderStatus").asInt());
    }

    @Test
    void cancelledOrderCannotBePaid() throws Exception {
        String no=newOrder();
        assertEquals(204,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertEquals(409,send(owner,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(0,history(owner,no).size());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void duplicateSuccessfulPaymentReturnsOriginalWithoutChargingAgain() throws Exception {
        String no=newOrder(); JsonNode first=pay(no,"SUCCESS");
        JsonNode repeated=pay(no,"SUCCESS");
        JsonNode repeatedWithDifferentTestOutcome=pay(no,"FAILURE");
        assertEquals(first.get("paymentNo"),repeated.get("paymentNo"));
        assertEquals(first.get("paymentNo"),repeatedWithDifferentTestOutcome.get("paymentNo"));
        assertEquals(1,history(owner,no).size());
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.times(1)).pay(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void concurrentPaymentRequestsProduceOneSuccessfulRecord() throws Exception {
        String no=newOrder();
        var a=asyncRequest("POST",payPath(no),Map.of());
        var b=asyncRequest("POST",payPath(no),Map.of());
        var first=a.get(); var second=b.get();
        assertEquals(200,first.statusCode(),first.body()); assertEquals(200,second.statusCode(),second.body());
        assertEquals(json.readTree(first.body()).get("paymentNo"),json.readTree(second.body()).get("paymentNo"));
        assertEquals(1,history(owner,no).size());
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.times(1)).pay(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void paymentAndCancellationRaceHasExactlyOneWinner() throws Exception {
        String no=newOrder();
        var payment=asyncRequest("POST",payPath(no),Map.of());
        var cancellation=asyncRequest("POST","/orders/"+no+"/cancel",null);
        var p=payment.get(); var c=cancellation.get();
        assertTrue((p.statusCode()==200&&c.statusCode()==409)||(p.statusCode()==409&&c.statusCode()==204),p.body()+c.body());
        if(p.statusCode()==200) {
            assertEquals(2,order(owner,no).get("orderStatus").asInt());
            assertStock(firstProductId,8); assertStock(secondProductId,17);
            assertEquals(1,history(owner,no).size());
        } else {
            assertEquals(1,order(owner,no).get("orderStatus").asInt());
            assertStock(firstProductId,10); assertStock(secondProductId,20);
            assertEquals(0,history(owner,no).size());
        }
    }

    @Test
    void databaseFailureRollsBackPaymentRecordAndOrderChange() throws Exception {
        String no=newOrder();
        org.mockito.Mockito.doThrow(new IllegalStateException("Injected order persistence failure"))
            .when(orderMapper).markPaid(org.mockito.ArgumentMatchers.anyLong(),org.mockito.ArgumentMatchers.anyInt());
        assertEquals(500,send(owner,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(0,history(owner,no).size());
        assertEquals(0,order(owner,no).get("orderStatus").asInt());
        org.mockito.Mockito.reset(orderMapper);
        assertEquals("SUCCEEDED",pay(no,"SUCCESS").get("status").asText());
    }

    @Test
    void unverifiedGatewayAmountCannotMarkOrderPaid() throws Exception {
        String no=newOrder();
        org.mockito.Mockito.doAnswer(invocation -> {
            com.example.minimall.payment.PaymentCommand command=invocation.getArgument(0);
            return new com.example.minimall.payment.PaymentResult(true,command.paymentNo(),
                new BigDecimal("0.01"),"WRONG_AMOUNT",java.time.LocalDateTime.now(),null);
        }).when(gateway).pay(org.mockito.ArgumentMatchers.any());
        assertEquals(502,send(owner,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(0,history(owner,no).size());
        assertEquals(0,order(owner,no).get("orderStatus").asInt());
    }

    @Test
    void invalidOutcomeAndBodyAreRejectedWithoutPayment() throws Exception {
        String no=newOrder();
        assertEquals(400,send(owner,"POST",payPath(no),Map.of("outcome","UNKNOWN")).statusCode());
        Map<String,Object> body=new LinkedHashMap<>(); body.put("outcome",null);
        assertEquals(400,send(owner,"POST",payPath(no),body).statusCode());
        assertEquals(400,send(owner,"POST",payPath(no),null).statusCode());
        assertEquals(0,history(owner,no).size());
        assertEquals(0,order(owner,no).get("orderStatus").asInt());
    }

    @Test
    void databaseGuardsAgainstTwoSuccessfulRecordsForSameOrder() throws Exception {
        String no=newOrder(); JsonNode first=pay(no,"SUCCESS");
        assertThrows(DataIntegrityViolationException.class,() -> jdbc.update(
            "INSERT INTO payment(payment_no,order_id,amount,channel,status,channel_trade_no,paid_time) VALUES(?,?,440,'MOCK','SUCCEEDED',?,CURRENT_TIMESTAMP)",
            UUID.randomUUID().toString().replace("-",""),first.get("orderId").asLong(),UUID.randomUUID().toString()));
        assertEquals(1,history(owner,no).size());
    }

    @Test
    void mockRouteCannotDriveOtherPaymentChannels() throws Exception {
        String no=newOrder();
        org.mockito.Mockito.doReturn("REAL").when(gateway).channel();
        assertEquals(404,send(owner,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(0,history(owner,no).size());
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.never()).pay(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void failedPaymentStillAllowsCancellingWholeOrder() throws Exception {
        String no=newOrder(); pay(no,"FAILURE");
        assertEquals(204,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertEquals(1,history(owner,no).size());
        assertEquals("FAILED",history(owner,no).get(0).get("status").asText());
        assertEquals(1,order(owner,no).get("orderStatus").asInt());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    private String newOrder() throws Exception {
        add(owner,firstProductId,2); add(owner,secondProductId,3);
        return checkout(owner,addressId);
    }
    private String payPath(String no) { return historyPath(no)+"/mock"; }
    private String historyPath(String no) { return "/orders/"+no+"/payments"; }
    private JsonNode pay(String no,String outcome) throws Exception {
        var response=send(owner,"POST",payPath(no),Map.of("outcome",outcome));
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private JsonNode history(HttpClient user,String no) throws Exception {
        var response=send(user,"GET",historyPath(no),null);
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private CompletableFuture<HttpResponse<String>> asyncRequest(String method,String path,Object body) {
        return CompletableFuture.supplyAsync(() -> {
            try { return send(owner,method,path,body); }
            catch(Exception e) { throw new RuntimeException(e); }
        });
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
