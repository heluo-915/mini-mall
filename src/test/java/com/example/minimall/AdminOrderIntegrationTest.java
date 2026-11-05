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
class AdminOrderIntegrationTest {
    @Autowired com.example.minimall.service.OrderExpirationService expiration;
    private String ownerName;
    private String peerName;
    private String fixtureSuffix;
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
        fixtureSuffix=suffix;
        String ownerName = "cart_owner_" + suffix;
        this.ownerName=ownerName;
        String peerName = "cart_peer_" + suffix;
        this.peerName=peerName;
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
    void onlyLoggedInAdministratorsCanUseListAndDetail() throws Exception {
        String no=newOrder();
        assertEquals(401,send(client(),"GET","/admin/orders",null).statusCode());
        assertEquals(401,send(client(),"GET","/admin/orders/"+no,null).statusCode());
        assertEquals(403,send(owner,"GET","/admin/orders",null).statusCode());
        assertEquals(403,send(owner,"GET","/admin/orders/"+no,null).statusCode());
        assertEquals(403,send(peer,"GET","/admin/orders?userId="+adminId+"&role=ADMIN",null).statusCode());
        assertEquals(403,send(peer,"GET","/orders/"+no,null).statusCode());
        assertEquals(403,send(admin,"GET","/orders/"+no,null).statusCode());
        assertEquals(200,send(admin,"GET","/admin/orders/"+no,null).statusCode());
    }

    @Test
    void administratorCanListOrdersAcrossBuyersAndSeeSafeUsernames() throws Exception {
        String first=newOrder(),second=peerOrder();
        JsonNode page=adminPage(Map.of("username",fixtureSuffix));
        assertEquals(2,page.get("total").asInt()); assertEquals(2,page.get("records").size());
        assertEquals(second,page.get("records").get(0).get("orderNo").asText());
        assertEquals(peerName,page.get("records").get(0).get("buyerUsername").asText());
        assertEquals(first,page.get("records").get(1).get("orderNo").asText());
        assertEquals(ownerName,page.get("records").get(1).get("buyerUsername").asText());
        assertFalse(page.toString().toLowerCase().contains("password"));
    }

    @Test
    void orderNumberFilterSupportsPartialTextAndDoesNotTreatWildcardsAsPatterns() throws Exception {
        String no=newOrder(); peerOrder();
        JsonNode page=adminPage(Map.of("orderNo",no.substring(5,20),"userId",ownerId.toString()));
        assertEquals(1,page.get("total").asInt()); assertEquals(no,page.get("records").get(0).get("orderNo").asText());
        for(String text:new String[]{"%","_","' OR 1=1 --"}) {
            JsonNode empty=adminPage(Map.of("orderNo",text,"userId",ownerId.toString()));
            assertEquals(0,empty.get("total").asInt()); assertEquals(0,empty.get("records").size());
        }
    }

    @Test
    void buyerAndUsernameFiltersCombineAndTrimInput() throws Exception {
        String no=newOrder(); peerOrder();
        JsonNode page=adminPage(Map.of("userId",ownerId.toString(),"username","  "+ownerName+"  "));
        assertEquals(1,page.get("total").asInt()); assertEquals(no,page.get("records").get(0).get("orderNo").asText());
        assertEquals(0,adminPage(Map.of("userId",ownerId.toString(),"username",peerName)).get("total").asInt());
        assertEquals(0,adminPage(Map.of("username","%"+fixtureSuffix)).get("total").asInt());
    }

    @Test
    void everyOrderStateCanBeFilteredIncludingUnpaidZero() throws Exception {
        String unpaid=newOrder(),cancelled=newOrder();
        assertEquals(204,send(owner,"POST","/orders/"+cancelled+"/cancel",null).statusCode());
        String paid=paidOrder(),processing=paidOrder(); apply(processing);
        String refunded=paidOrder(); long requestId=apply(refunded).get("id").asLong(); review(requestId,true,"同意","SUCCESS");
        String[] numbers={unpaid,cancelled,paid,processing,refunded};
        for(int state=0;state<=4;state++) {
            JsonNode page=adminPage(Map.of("userId",ownerId.toString(),"status",String.valueOf(state)));
            assertEquals(1,page.get("total").asInt());
            assertEquals(numbers[state],page.get("records").get(0).get("orderNo").asText());
        }
    }

    @Test
    void detailIncludesSnapshotsAndCompletePaymentAndRefundHistory() throws Exception {
        String no=newOrder(); pay(no,"FAILURE"); pay(no,"SUCCESS");
        long rejected=apply(no).get("id").asLong(); review(rejected,false,"补充说明","SUCCESS");
        long next=apply(no).get("id").asLong(); review(next,true,"同意","FAILURE"); review(next,true,"重试","SUCCESS");
        jdbc.update("UPDATE product SET name='Modified catalog',price=1 WHERE id=?",firstProductId);
        assertEquals(204,send(owner,"DELETE","/addresses/"+addressId,null).statusCode());
        JsonNode detail=adminDetail(no),order=detail.get("order");
        assertEquals(ownerName,order.get("buyerUsername").asText());
        assertEquals(4,order.get("orderStatus").asInt()); assertEquals(2,order.get("items").size());
        amountEquals("440.00",order.get("totalAmount")); amountEquals("100.00",order.get("items").get(0).get("productPrice"));
        assertTrue(order.get("items").get(0).get("productName").asText().startsWith("CartTest-"));
        assertEquals("原收件人",order.get("shippingAddress").get("receiverName").asText());
        assertEquals("测试路1号",order.get("shippingAddress").get("detailAddress").asText());
        assertEquals(2,detail.get("payments").size());
        assertEquals("SUCCEEDED",detail.get("payments").get(0).get("status").asText());
        assertEquals("FAILED",detail.get("payments").get(1).get("status").asText());
        assertEquals(2,detail.get("refunds").size());
        JsonNode refund=detail.get("refunds").get(0);
        assertEquals("REFUNDED",refund.get("status").asText()); assertEquals(2,refund.get("attempts").size());
        assertEquals("SUCCEEDED",refund.get("attempts").get(0).get("status").asText());
        assertEquals("FAILED",refund.get("attempts").get(1).get("status").asText());
        assertEquals("REJECTED",detail.get("refunds").get(1).get("status").asText());
        assertFalse(detail.toString().toLowerCase().contains("password"));
    }

    @Test
    void invalidFiltersPaginationAndUnknownOrderReturnAppropriateErrors() throws Exception {
        for(Map<String,String> filters:java.util.List.of(Map.of("pageNum","0"),Map.of("pageSize","0"),
                Map.of("pageSize","101"),Map.of("status","5"),Map.of("status","-1"),Map.of("userId","0"),
                Map.of("userId","-1"),Map.of("orderNo","x".repeat(65)),Map.of("username","x".repeat(51)),
                Map.of("pageNum","abc"),Map.of("userId","not-a-number"))) {
            assertEquals(400,send(admin,"GET",listPath(filters),null).statusCode(),filters.toString());
        }
        assertEquals(404,send(admin,"GET","/admin/orders/missing",null).statusCode());
        assertEquals(403,send(owner,"GET","/admin/orders/missing",null).statusCode());
    }

    @Test
    void paginationAndCountUseIdenticalFiltersWithStableNewestFirstOrder() throws Exception {
        String first=newOrder(),second=newOrder(),third=newOrder();
        JsonNode page=adminPage(Map.of("userId",ownerId.toString(),"pageNum","1","pageSize","1"));
        assertEquals(3,page.get("total").asInt()); assertEquals(third,page.get("records").get(0).get("orderNo").asText());
        page=adminPage(Map.of("userId",ownerId.toString(),"pageNum","2","pageSize","1"));
        assertEquals(3,page.get("total").asInt()); assertEquals(second,page.get("records").get(0).get("orderNo").asText());
        page=adminPage(Map.of("userId",ownerId.toString(),"pageNum","3","pageSize","1"));
        assertEquals(first,page.get("records").get(0).get("orderNo").asText());
        page=adminPage(Map.of("userId",ownerId.toString(),"pageNum","4","pageSize","1"));
        assertEquals(3,page.get("total").asInt()); assertEquals(0,page.get("records").size());
    }

    @Test
    void roleRevocationTakesEffectWithoutLoggingOut() throws Exception {
        String no=newOrder(); assertEquals(200,send(admin,"GET","/admin/orders/"+no,null).statusCode());
        jdbc.update("UPDATE app_user SET role='USER' WHERE id=?",adminId);
        assertEquals(403,send(admin,"GET","/admin/orders",null).statusCode());
        assertEquals(403,send(admin,"GET","/admin/orders/"+no,null).statusCode());
    }

    @Test
    void timeoutClosureReasonAndDeadlineAreVisibleToAdministrator() throws Exception {
        String no=newOrder();
        jdbc.update("UPDATE orders SET create_time=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 31 MINUTE) WHERE order_no=?",no);
        assertTrue(expiration.closeIfExpired(no));
        JsonNode order=adminDetail(no).get("order");
        assertEquals(1,order.get("orderStatus").asInt());
        assertEquals("PAYMENT_TIMEOUT",order.get("cancelReason").asText()); assertFalse(order.get("cancelTime").isNull());
    }

    @Test
    void historicalSingleProductOrdersRemainReadableWithoutAddressOrPayment() throws Exception {
        String no=UUID.randomUUID().toString().replace("-", "");
        jdbc.update("INSERT INTO orders(order_no,user_id,product_id,product_name,product_price,buy_num,total_amount,order_status) VALUES(?,?,?,'历史商品',30,1,30,1)",no,ownerId,firstProductId);
        JsonNode detail=adminDetail(no);
        assertEquals(1,detail.get("order").get("items").size());
        assertTrue(detail.get("order").get("shippingAddress").isNull());
        assertEquals(0,detail.get("payments").size()); assertEquals(0,detail.get("refunds").size());
    }

    @Test
    void adminQueriesDoNotMutateOrdersPaymentsOrInventory() throws Exception {
        String no=paidOrder(); long requestId=apply(no).get("id").asLong();
        JsonNode before=order(owner,no);
        for(int i=0;i<3;i++) { adminPage(Map.of("userId",ownerId.toString())); adminDetail(no); }
        JsonNode after=order(owner,no);
        assertEquals(before.get("orderStatus"),after.get("orderStatus"));
        assertEquals(requestId,after.get("latestRefund").get("id").asLong());
        assertEquals("PENDING",after.get("latestRefund").get("status").asText());
        assertEquals(1,history(owner,no).size()); assertStock(firstProductId,8); assertStock(secondProductId,17);
    }

    private String listPath(Map<String,String> filters) {
        return "/admin/orders?"+filters.entrySet().stream().map(e -> e.getKey()+"="+
            java.net.URLEncoder.encode(e.getValue(),java.nio.charset.StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));
    }
    private JsonNode adminPage(Map<String,String> filters) throws Exception {
        var response=send(admin,"GET",listPath(filters),null);
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private JsonNode adminDetail(String no) throws Exception {
        var response=send(admin,"GET","/admin/orders/"+no,null);
        assertEquals(200,response.statusCode(),response.body()); return json.readTree(response.body());
    }
    private String peerOrder() throws Exception {
        add(peer,firstProductId,2); add(peer,secondProductId,3); return checkout(peer,peerAddressId);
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


    private void amountEquals(String expected, JsonNode actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(actual.asText())));
    }

    private void assertStock(Long productId, int expected) {
        assertEquals(expected, jdbc.queryForObject("SELECT stock FROM product WHERE id=?", Integer.class, productId));
    }
}
