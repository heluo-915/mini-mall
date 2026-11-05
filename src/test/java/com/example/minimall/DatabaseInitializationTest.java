package com.example.minimall;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties="app.order.expiration.enabled=false")
class DatabaseInitializationTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void testProfileUsesIndependentSchemaAndCreatesAllRequiredTables() {
        String database=jdbc.queryForObject("SELECT DATABASE()",String.class);
        assertNotNull(database);
        assertTrue(database.startsWith("mini_mall_test"),"Use a dedicated mini_mall_test schema");
        Set<String> expected=Set.of("app_user","category","product","orders","user_address","cart_item",
                "order_item","order_shipping_address","payment","refund_request","refund_payment");
        Set<String> actual=new HashSet<>(jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE()",String.class));
        assertTrue(actual.containsAll(expected));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='orders' AND column_name='cancel_reason'",Integer.class));
    }

    @Test
    void completeSchemaCanBeAppliedTwiceWithoutRemovingExistingRecords() {
        String marker="schema_check_"+UUID.randomUUID().toString().replace("-","");
        jdbc.update("INSERT INTO category(name) VALUES(?)",marker);
        Long id=jdbc.queryForObject("SELECT id FROM category WHERE name=?",Long.class,marker);
        try {
            for(int repeat=0;repeat<2;repeat++) {
                ResourceDatabasePopulator populator=new ResourceDatabasePopulator();
                populator.setSqlScriptEncoding("UTF-8");
                for(String script:List.of("000_core_schema.sql","001_user_address.sql","002_cart_item.sql",
                        "003_multi_product_orders.sql","004_payment.sql","005_refund.sql","006_order_expiration.sql"))
                    populator.addScript(new FileSystemResource("sql/"+script));
                populator.execute(jdbc.getDataSource());
                assertEquals(id,jdbc.queryForObject("SELECT id FROM category WHERE name=?",Long.class,marker));
            }
        } finally {
            jdbc.update("DELETE FROM category WHERE id=? AND name=?",id,marker);
        }
    }
}
