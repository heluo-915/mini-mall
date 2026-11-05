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
class OrderExpirationIntegrationTest {
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.payment.MockPaymentGateway gateway;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.mapper.OrderMapper orderMapper;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.mapper.ProductMapper productMapper;
    @Autowired com.example.minimall.service.OrderExpirationService expiration;
    @Autowired com.example.minimall.config.OrderExpirationProperties expirationProperties;
    @Autowired org.springframework.context.ApplicationContext context;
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
        org.mockito.Mockito.reset(gateway,orderMapper,productMapper);
        expirationProperties.setTimeoutMinutes(30);
        expirationProperties.setBatchSize(100);
        expirationProperties.setMaxBatches(10);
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
    void expiredMultiProductOrderClosesAndRestoresStockExactlyOnce() throws Exception {
        String no=newOrder(); age(no,31);
        assertTrue(order(owner,no).get("paymentExpired").asBoolean());
        assertTrue(expiration.closeIfExpired(no));
        JsonNode closed=order(owner,no);
        assertEquals(1,closed.get("orderStatus").asInt());
        assertEquals("PAYMENT_TIMEOUT",closed.get("cancelReason").asText());
        assertFalse(closed.get("cancelTime").isNull()); assertFalse(closed.get("paymentExpired").asBoolean());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        assertFalse(expiration.closeIfExpired(no));
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        assertEquals(0,cart(owner).get("items").size());
        assertEquals(0,history(owner,no).size());
    }

    @Test
    void recentOrderRemainsPayableAndDeadlineIsExposed() throws Exception {
        String no=newOrder(); age(no,29);
        JsonNode current=order(owner,no);
        var created=java.time.LocalDateTime.parse(current.get("createTime").asText());
        var deadline=java.time.LocalDateTime.parse(current.get("paymentDeadline").asText());
        assertEquals(created.plusMinutes(30),deadline); assertFalse(current.get("paymentExpired").asBoolean());
        assertFalse(expiration.closeIfExpired(no));
        assertEquals("SUCCEEDED",pay(no,"SUCCESS").get("status").asText());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void deadlineBoundaryIsInclusive() throws Exception {
        String no=newOrder(); age(no,30);
        assertTrue(expiration.closeIfExpired(no));
        assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void paidRefundingRefundedAndAlreadyCancelledStatesAreNeverClosed() throws Exception {
        String no=newOrder(); pay(no,"SUCCESS"); age(no,60);
        for(int status:new int[]{2,3,4,1}) {
            jdbc.update("UPDATE orders SET order_status=? WHERE order_no=?",status,no);
            assertFalse(expiration.closeIfExpired(no));
            assertEquals(status,order(owner,no).get("orderStatus").asInt());
            assertStock(firstProductId,8); assertStock(secondProductId,17);
        }
        assertFalse(expiration.closeIfExpired("missing"));
    }

    @Test
    void manualCancellationRetainsItsOwnReasonAndCannotRestockTwice() throws Exception {
        String no=newOrder(); age(no,31);
        assertEquals(204,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertEquals("USER",order(owner,no).get("cancelReason").asText());
        assertFalse(expiration.closeIfExpired(no)); assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void latePaymentIsRejectedBeforeGatewayEvenWhenScanHasNotRun() throws Exception {
        String no=newOrder(); age(no,31);
        var response=send(owner,"POST",payPath(no),Map.of());
        assertEquals(409,response.statusCode(),response.body());
        assertTrue(response.body().contains("支付期限"));
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.never()).pay(org.mockito.ArgumentMatchers.any());
        assertEquals(0,history(owner,no).size()); assertEquals(0,order(owner,no).get("orderStatus").asInt());
        assertTrue(expiration.closeIfExpired(no)); assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void conditionalPaidWriteAlsoChecksDeadlineAndRollsBackMockAttempt() throws Exception {
        String no=newOrder();
        org.mockito.Mockito.doAnswer(invocation -> {
            com.example.minimall.payment.PaymentCommand command=invocation.getArgument(0);
            // Move the fixture deadline during the local channel call to exercise the final SQL guard.
            jdbc.update("UPDATE orders SET create_time=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 31 MINUTE) WHERE order_no=?",no);
            return new com.example.minimall.payment.PaymentResult(true,command.paymentNo(),command.amount(),
                    "MOCK_BOUNDARY",java.time.LocalDateTime.now(),null);
        }).when(gateway).pay(org.mockito.ArgumentMatchers.any());
        assertEquals(409,send(owner,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(0,history(owner,no).size()); assertEquals(0,order(owner,no).get("orderStatus").asInt());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void concurrentManualAndAutomaticCancellationRestockOnlyOnce() throws Exception {
        String no=newOrder(); age(no,31);
        var closing=asyncClose(no);
        var manual=asyncRequest("POST","/orders/"+no+"/cancel",null);
        boolean autoWon=closing.get(); int manualStatus=manual.get().statusCode();
        assertTrue((autoWon&&manualStatus==409)||(!autoWon&&manualStatus==204));
        assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void concurrentLatePaymentAndExpirationCannotProducePaidCancelledOrder() throws Exception {
        String no=newOrder(); age(no,31);
        var paying=asyncRequest("POST",payPath(no),Map.of()); var closing=asyncClose(no);
        assertEquals(409,paying.get().statusCode()); assertTrue(closing.get());
        assertEquals(1,order(owner,no).get("orderStatus").asInt()); assertEquals(0,history(owner,no).size());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void staleScanCandidateDoesNotCloseRecentPayment() throws Exception {
        String no=newOrder();
        var paying=asyncRequest("POST",payPath(no),Map.of()); var closing=asyncClose(no);
        assertEquals(200,paying.get().statusCode()); assertFalse(closing.get());
        assertEquals(2,order(owner,no).get("orderStatus").asInt()); assertStock(firstProductId,8);
    }

    @Test
    void failedRestorationRollsBackStatusReasonAndEveryStockWrite() throws Exception {
        String no=newOrder(); age(no,31);
        org.mockito.Mockito.doReturn(0).when(productMapper).restoreStock(secondProductId,3);
        assertThrows(com.example.minimall.exception.OrderCancelException.class,() -> expiration.closeIfExpired(no));
        JsonNode current=order(owner,no);
        assertEquals(0,current.get("orderStatus").asInt()); assertTrue(current.get("cancelReason").isNull());
        assertTrue(current.get("cancelTime").isNull()); assertStock(firstProductId,8); assertStock(secondProductId,17);
        org.mockito.Mockito.reset(productMapper);
        assertTrue(expiration.closeIfExpired(no)); assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void legacySingleProductOrderAlsoExpiresCorrectly() throws Exception {
        String no=UUID.randomUUID().toString().replace("-", "");
        jdbc.update("INSERT INTO orders(order_no,user_id,product_id,product_name,product_price,buy_num,total_amount,order_status) VALUES(?,?,?,'历史商品',100,2,200,0)",no,ownerId,firstProductId);
        jdbc.update("UPDATE product SET stock=8 WHERE id=?",firstProductId); age(no,60);
        assertTrue(expiration.closeIfExpired(no)); assertStock(firstProductId,10);
        assertEquals("PAYMENT_TIMEOUT",order(owner,no).get("cancelReason").asText());
    }

    @Test
    void schedulerContinuesAfterBrokenOrderWithoutAffectingOtherTransactions() throws Exception {
        String bad=newOrder(),good=newOrder(); age(bad,31); age(good,31);
        breakSecondLine(bad);
        var candidates=java.util.List.of(orderMapper.findByOrderNo(bad),orderMapper.findByOrderNo(good));
        org.mockito.Mockito.doReturn(candidates).when(orderMapper).findExpiredCandidates(30,0L,100);
        scheduler().closeExpiredOrders();
        assertEquals(0,order(owner,bad).get("orderStatus").asInt());
        assertEquals(1,order(owner,good).get("orderStatus").asInt());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void boundedScanResumesAfterItsCursorAndRetriesFailedOrdersOnNextCycle() throws Exception {
        String bad=newOrder(),good=newOrder(); age(bad,31); age(good,31); breakSecondLine(bad);
        var badOrder=orderMapper.findByOrderNo(bad); var goodOrder=orderMapper.findByOrderNo(good);
        expirationProperties.setBatchSize(1); expirationProperties.setMaxBatches(1);
        org.mockito.Mockito.doReturn(java.util.List.of(badOrder)).when(orderMapper).findExpiredCandidates(30,0L,1);
        org.mockito.Mockito.doReturn(java.util.List.of(goodOrder)).when(orderMapper).findExpiredCandidates(30,badOrder.getId(),1);
        org.mockito.Mockito.doReturn(java.util.List.of()).when(orderMapper).findExpiredCandidates(30,goodOrder.getId(),1);
        var scheduler=scheduler(); scheduler.closeExpiredOrders(); scheduler.closeExpiredOrders(); scheduler.closeExpiredOrders();
        assertEquals(1,order(owner,good).get("orderStatus").asInt());
        scheduler.closeExpiredOrders();
        org.mockito.Mockito.verify(orderMapper,org.mockito.Mockito.times(2)).findExpiredCandidates(30,0L,1);
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void candidateQueryFiltersStateAndDeadlineAndSupportsKeysetPaging() throws Exception {
        String due=newOrder(),recent=newOrder(),paid=newOrder(); pay(paid,"SUCCESS"); age(due,31); age(paid,31);
        long id=orderMapper.findByOrderNo(due).getId();
        var candidates=orderMapper.findExpiredCandidates(30,id-1,100);
        assertTrue(candidates.stream().anyMatch(item -> item.getOrderNo().equals(due)));
        assertFalse(candidates.stream().anyMatch(item -> item.getOrderNo().equals(recent)||item.getOrderNo().equals(paid)));
        assertTrue(orderMapper.findExpiredCandidates(30,id,100).stream().noneMatch(item -> item.getOrderNo().equals(due)));
    }

    @Test
    void migrationIsRepeatableAndPreservesOrderData() throws Exception {
        String no=newOrder();
        ResourceDatabasePopulator populator=new ResourceDatabasePopulator(new FileSystemResource("sql/006_order_expiration.sql"));
        populator.setSqlScriptEncoding("UTF-8"); populator.execute(jdbc.getDataSource());
        assertEquals(0,order(owner,no).get("orderStatus").asInt()); assertStock(firstProductId,8);
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='orders' AND column_name='cancel_reason'",Integer.class));
    }

    @Test
    void testContextDisablesBackgroundScanAndProductionConfigRegistersScheduler() {
        assertTrue(context.getBeansOfType(com.example.minimall.scheduling.OrderExpirationScheduler.class).isEmpty());
        assertEquals(30,expirationProperties.getTimeoutMinutes());
        new org.springframework.boot.test.context.runner.ApplicationContextRunner()
            .withUserConfiguration(com.example.minimall.config.OrderExpirationSchedulingConfig.class)
            .withBean(com.example.minimall.mapper.OrderMapper.class,() -> org.mockito.Mockito.mock(com.example.minimall.mapper.OrderMapper.class))
            .withBean(com.example.minimall.service.OrderExpirationService.class,() -> org.mockito.Mockito.mock(com.example.minimall.service.OrderExpirationService.class))
            .withBean(com.example.minimall.config.OrderExpirationProperties.class,com.example.minimall.config.OrderExpirationProperties::new)
            .withPropertyValues("app.order.expiration.initial-delay-ms=3600000")
            .run(ctx -> assertEquals(1,ctx.getBeansOfType(com.example.minimall.scheduling.OrderExpirationScheduler.class).size()));
    }

    private void age(String no,int minutes) {
        jdbc.update("UPDATE orders SET create_time=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL ? MINUTE) WHERE order_no=?",minutes,no);
    }
    private void breakSecondLine(String no) {
        jdbc.update("UPDATE order_item SET product_id=? WHERE order_id=(SELECT id FROM orders WHERE order_no=?) AND product_id=?",Long.MAX_VALUE,no,secondProductId);
    }
    private com.example.minimall.scheduling.OrderExpirationScheduler scheduler() {
        return new com.example.minimall.scheduling.OrderExpirationScheduler(orderMapper,expiration,expirationProperties);
    }
    private CompletableFuture<Boolean> asyncClose(String no) {
        return CompletableFuture.supplyAsync(() -> expiration.closeIfExpired(no));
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
