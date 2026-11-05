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
class RefundIntegrationTest {
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.payment.MockPaymentGateway gateway;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.mapper.OrderMapper orderMapper;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.example.minimall.mapper.ProductMapper productMapper;
    private Long adminId;
    private HttpClient admin;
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
        String adminName="refund_admin_"+suffix;
        jdbc.update("INSERT INTO app_user(username,password_hash,role) VALUES(?,?,'ADMIN')",adminName,hash);
        adminId=jdbc.queryForObject("SELECT id FROM app_user WHERE username=?",Long.class,adminName);
        admin=login(adminName);
    }

    @AfterEach
    void cleanOnlyTestData() {
        org.mockito.Mockito.reset(gateway,orderMapper,productMapper);
        for(Long user: new Long[]{ownerId,peerId}) if(user!=null) {
            jdbc.update("DELETE FROM refund_payment WHERE order_id IN (SELECT id FROM orders WHERE user_id=?)",user);
            jdbc.update("DELETE FROM refund_request WHERE user_id=?",user);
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
        if (adminId != null) { jdbc.update("DELETE FROM app_user WHERE id=?",adminId); adminId=null; }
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
    void fullRefundRecordsAuditAndRefundFlowAndRestoresAllStock() throws Exception {
        String no=paidOrder();
        var response=send(owner,"POST",refundPath(no),Map.of("reason","不需要了","amount","0.01","status","REFUNDED"));
        assertEquals(201,response.statusCode(),response.body());
        JsonNode request=json.readTree(response.body());
        assertEquals("PENDING",request.get("status").asText());
        amountEquals("440.00",request.get("amount"));
        assertEquals(3,order(owner,no).get("orderStatus").asInt());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
        JsonNode completed=review(request.get("id").asLong(),true,"同意退款","SUCCESS");
        assertEquals("REFUNDED",completed.get("status").asText());
        assertEquals(adminId.longValue(),completed.get("reviewerId").asLong());
        assertFalse(completed.get("reviewTime").isNull()); assertFalse(completed.get("refundTime").isNull());
        JsonNode attempt=completed.get("attempts").get(0);
        assertEquals("SUCCEEDED",attempt.get("status").asText()); amountEquals("440.00",attempt.get("amount"));
        assertTrue(attempt.get("channelRefundNo").asText().startsWith("MOCK_REFUND_"));
        assertEquals(4,order(owner,no).get("orderStatus").asInt());
        assertEquals("SUCCEEDED",order(owner,no).get("payment").get("status").asText());
        assertEquals("REFUNDED",order(owner,no).get("latestRefund").get("status").asText());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        assertEquals(409,send(owner,"POST",refundPath(no),Map.of("reason","重复")).statusCode());
        assertEquals(409,send(owner,"POST",payPath(no),Map.of()).statusCode());
    }

    @Test
    void rejectionRequiresReasonKeepsStockAndAllowsNewApplication() throws Exception {
        String no=paidOrder(); JsonNode request=apply(no); long id=request.get("id").asLong();
        assertEquals(400,send(admin,"POST",reviewPath(id),Map.of("approved",false,"remark","  ")).statusCode());
        assertEquals("PENDING",refunds(owner,no).get(0).get("status").asText());
        JsonNode rejected=review(id,false,"请补充原因","SUCCESS");
        assertEquals("REJECTED",rejected.get("status").asText());
        assertEquals(0,rejected.get("attempts").size()); assertEquals(2,order(owner,no).get("orderStatus").asInt());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
        JsonNode next=apply(no); assertNotEquals(id,next.get("id").asLong());
        assertEquals(2,refunds(owner,no).size());
        assertEquals(409,send(admin,"POST",reviewPath(id),Map.of("approved",true)).statusCode());
    }

    @Test
    void duplicateApplicationAndPaymentOrCancellationDuringRefundAreRejected() throws Exception {
        String no=paidOrder(); apply(no);
        assertEquals(409,send(owner,"POST",refundPath(no),Map.of("reason","重复")).statusCode());
        assertEquals(409,send(owner,"POST",payPath(no),Map.of()).statusCode());
        assertEquals(409,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertEquals(1,refunds(owner,no).size());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void failedRefundPreservesApprovalAndRetriesWithoutDuplicateRestock() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        JsonNode failed=review(id,true,"同意","FAILURE");
        assertEquals("APPROVED",failed.get("status").asText());
        assertEquals("FAILED",failed.get("attempts").get(0).get("status").asText());
        assertTrue(failed.get("refundTime").isNull()); assertEquals(3,order(owner,no).get("orderStatus").asInt());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
        assertEquals(409,send(admin,"POST",reviewPath(id),Map.of("approved",false,"remark","改变主意")).statusCode());
        JsonNode completed=review(id,true,"重试","SUCCESS");
        assertEquals(2,completed.get("attempts").size());
        assertEquals("SUCCEEDED",completed.get("attempts").get(0).get("status").asText());
        assertEquals("FAILED",completed.get("attempts").get(1).get("status").asText());
        JsonNode repeated=review(id,true,"重复点击","SUCCESS");
        assertEquals(2,repeated.get("attempts").size());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.times(2)).refund(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void ownershipAndAdminPermissionsAreCheckedOnServer() throws Exception {
        String no=paidOrder();
        assertEquals(401,send(client(),"POST",refundPath(no),Map.of("reason","退款")).statusCode());
        assertEquals(401,send(client(),"GET",refundPath(no),null).statusCode());
        assertEquals(403,send(peer,"POST",refundPath(no),Map.of("reason","退款")).statusCode());
        assertEquals(403,send(peer,"GET",refundPath(no),null).statusCode());
        long id=apply(no).get("id").asLong();
        assertEquals(401,send(client(),"GET","/admin/refunds",null).statusCode());
        assertEquals(403,send(owner,"GET","/admin/refunds",null).statusCode());
        assertEquals(401,send(client(),"POST",reviewPath(id),Map.of("approved",true)).statusCode());
        assertEquals(403,send(owner,"POST",reviewPath(id),Map.of("approved",true)).statusCode());
        assertEquals(404,send(admin,"POST",reviewPath(Long.MAX_VALUE),Map.of("approved",true)).statusCode());
        assertEquals(404,send(owner,"GET",refundPath("missing"),null).statusCode());
    }

    @Test
    void unpaidAndCancelledOrdersCannotApply() throws Exception {
        String no=newOrder();
        assertEquals(409,send(owner,"POST",refundPath(no),Map.of("reason","退款")).statusCode());
        assertEquals(204,send(owner,"POST","/orders/"+no+"/cancel",null).statusCode());
        assertEquals(409,send(owner,"POST",refundPath(no),Map.of("reason","退款")).statusCode());
        assertEquals(0,refunds(owner,no).size());
    }

    @Test
    void reasonAndReviewValidationDoNotChangeState() throws Exception {
        String no=paidOrder();
        for(Object body: new Object[]{Map.of(),Map.of("reason","   "),Map.of("reason","长".repeat(501))})
            assertEquals(400,send(owner,"POST",refundPath(no),body).statusCode());
        assertEquals(2,order(owner,no).get("orderStatus").asInt());
        long id=apply(no).get("id").asLong();
        assertEquals(400,send(admin,"POST",reviewPath(id),Map.of()).statusCode());
        assertEquals(400,send(admin,"POST",reviewPath(id),Map.of("approved",true,"remark","长".repeat(501))).statusCode());
        assertEquals(400,send(admin,"POST",reviewPath(id),Map.of("approved",true,"outcome","UNKNOWN")).statusCode());
        assertEquals("PENDING",refunds(owner,no).get(0).get("status").asText());
    }

    @Test
    void concurrentApplicationsCreateOnlyOneRequest() throws Exception {
        String no=paidOrder();
        var a=asyncRequest("POST",refundPath(no),Map.of("reason","退款"));
        var b=asyncRequest("POST",refundPath(no),Map.of("reason","退款"));
        int first=a.get().statusCode(),second=b.get().statusCode();
        assertTrue((first==201&&second==409)||(first==409&&second==201));
        assertEquals(1,refunds(owner,no).size());
    }

    @Test
    void concurrentApprovalsReturnSameSuccessAndRestockOnlyOnce() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        var a=asyncReview(id,true); var b=asyncReview(id,true);
        var first=a.get(); var second=b.get();
        assertEquals(200,first.statusCode(),first.body()); assertEquals(200,second.statusCode(),second.body());
        assertEquals(1,json.readTree(first.body()).get("attempts").size());
        assertEquals(1,json.readTree(second.body()).get("attempts").size());
        assertStock(firstProductId,10); assertStock(secondProductId,20);
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.times(1)).refund(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void approveAndRejectRaceHasOnlyOneWinner() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        var a=asyncReview(id,true); var b=asyncReview(id,false);
        int first=a.get().statusCode(),second=b.get().statusCode();
        assertTrue((first==200&&second==409)||(first==409&&second==200),first+","+second);
        if(first==200) {
            assertEquals(4,order(owner,no).get("orderStatus").asInt());
            assertStock(firstProductId,10); assertStock(secondProductId,20);
        } else {
            assertEquals(2,order(owner,no).get("orderStatus").asInt());
            assertStock(firstProductId,8); assertStock(secondProductId,17);
        }
    }

    @Test
    void stockFailureRollsBackApprovalRefundFlowAndAllInventoryWrites() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        org.mockito.Mockito.doReturn(0).when(productMapper).restoreStock(secondProductId,3);
        assertEquals(409,send(admin,"POST",reviewPath(id),Map.of("approved",true)).statusCode());
        JsonNode request=refunds(owner,no).get(0);
        assertEquals("PENDING",request.get("status").asText());
        assertTrue(request.get("reviewTime").isNull()); assertEquals(0,request.get("attempts").size());
        assertEquals(3,order(owner,no).get("orderStatus").asInt());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
        org.mockito.Mockito.reset(productMapper);
        review(id,true,"重试","SUCCESS"); assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void gatewayAmountMismatchCannotCompleteRefund() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        org.mockito.Mockito.doAnswer(invocation -> {
            com.example.minimall.payment.RefundCommand command=invocation.getArgument(0);
            return new com.example.minimall.payment.RefundResult(true,command.refundNo(),new BigDecimal("0.01"),"WRONG",java.time.LocalDateTime.now(),null);
        }).when(gateway).refund(org.mockito.ArgumentMatchers.any());
        assertEquals(502,send(admin,"POST",reviewPath(id),Map.of("approved",true)).statusCode());
        assertEquals("PENDING",refunds(owner,no).get(0).get("status").asText());
        assertEquals(0,refunds(owner,no).get(0).get("attempts").size());
        assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    @Test
    void missingProductCannotPartiallyRefundOrRestock() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        jdbc.update("DELETE FROM product WHERE id=?",secondProductId);
        assertEquals(409,send(admin,"POST",reviewPath(id),Map.of("approved",true)).statusCode());
        assertStock(firstProductId,8); assertEquals(3,order(owner,no).get("orderStatus").asInt());
        assertEquals(0,refunds(owner,no).get(0).get("attempts").size());
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.never()).refund(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void adminFilteringPagingAndValidationWork() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        var response=send(admin,"GET","/admin/refunds?status=PENDING&pageNum=1&pageSize=1",null);
        assertEquals(200,response.statusCode(),response.body()); JsonNode page=json.readTree(response.body());
        assertEquals(1,page.get("records").size()); assertEquals(id,page.get("records").get(0).get("id").asLong());
        assertEquals(2,page.get("records").get(0).get("items").size());
        for(String query:new String[]{"status=FAILED","pageNum=0","pageSize=101"})
            assertEquals(400,send(admin,"GET","/admin/refunds?"+query,null).statusCode());
    }

    @Test
    void databasePreventsDuplicateActiveRequestAndSuccessfulRefund() throws Exception {
        String no=paidOrder(); JsonNode request=apply(no); long id=request.get("id").asLong();
        assertThrows(DataIntegrityViolationException.class,() -> jdbc.update(
            "INSERT INTO refund_request(request_no,order_id,user_id,payment_id,amount,reason,status) SELECT ?,order_id,user_id,payment_id,amount,'duplicate','PENDING' FROM refund_request WHERE id=?",
            UUID.randomUUID().toString().replace("-",""),id));
        review(id,true,"同意","SUCCESS");
        assertThrows(DataIntegrityViolationException.class,() -> jdbc.update(
            "INSERT INTO refund_payment(refund_no,request_id,order_id,payment_id,amount,channel,status,channel_refund_no,refund_time) SELECT ?,request_id,order_id,payment_id,amount,channel,'SUCCEEDED',?,CURRENT_TIMESTAMP FROM refund_payment WHERE request_id=?",
            UUID.randomUUID().toString().replace("-",""),UUID.randomUUID().toString(),id));
        assertStock(firstProductId,10); assertStock(secondProductId,20);
    }

    @Test
    void mockRefundDoesNotHandleRealPaymentRecords() throws Exception {
        String no=paidOrder(); long id=apply(no).get("id").asLong();
        jdbc.update("UPDATE payment SET channel='REAL' WHERE order_id=(SELECT id FROM orders WHERE order_no=?)",no);
        assertEquals(409,send(admin,"POST",reviewPath(id),Map.of("approved",true)).statusCode());
        assertEquals("PENDING",refunds(owner,no).get(0).get("status").asText());
        org.mockito.Mockito.verify(gateway,org.mockito.Mockito.never()).refund(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void historicalSingleProductOrderCanBePaidAndRefunded() throws Exception {
        String no=UUID.randomUUID().toString().replace("-", "");
        jdbc.update("INSERT INTO orders(order_no,user_id,product_id,product_name,product_price,buy_num,total_amount,order_status) VALUES(?,?,?,'历史商品',100,2,200,0)",no,ownerId,firstProductId);
        jdbc.update("UPDATE product SET stock=8 WHERE id=?",firstProductId);
        pay(no,"SUCCESS"); long id=apply(no).get("id").asLong();
        JsonNode result=review(id,true,"同意","SUCCESS");
        amountEquals("200.00",result.get("amount")); assertEquals(1,result.get("items").size());
        assertStock(firstProductId,10); assertEquals(4,order(owner,no).get("orderStatus").asInt());
    }

    private String refundPath(String no) { return "/orders/"+no+"/refunds"; }
    private String reviewPath(long id) { return "/admin/refunds/"+id+"/review"; }
    private String paidOrder() throws Exception { String no=newOrder(); pay(no,"SUCCESS"); return no; }
    private JsonNode apply(String no) throws Exception {
        var response=send(owner,"POST",refundPath(no),Map.of("reason","申请整单退款"));
        assertEquals(201,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private JsonNode review(long id,boolean approved,String remark,String outcome) throws Exception {
        var response=send(admin,"POST",reviewPath(id),Map.of("approved",approved,"remark",remark,"outcome",outcome));
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private JsonNode refunds(HttpClient user,String no) throws Exception {
        var response=send(user,"GET",refundPath(no),null);
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private CompletableFuture<HttpResponse<String>> asyncReview(long id,boolean approved) {
        return CompletableFuture.supplyAsync(() -> {
            try { return send(admin,"POST",reviewPath(id),Map.of("approved",approved,"remark","审核说明")); }
            catch(Exception e) { throw new RuntimeException(e); }
        });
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
