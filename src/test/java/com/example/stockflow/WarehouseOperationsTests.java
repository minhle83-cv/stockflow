package com.example.stockflow;

import com.example.stockflow.dto.StockReceiptRequest;
import com.example.stockflow.dto.StockReceiptRequest.Line;
import com.example.stockflow.exception.ConflictException;
import com.example.stockflow.security.JwtTokenProvider;
import com.example.stockflow.service.StockOperationsService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:3306/stockflow_final_demo_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.sql.init.mode=never",
        "app.seed-roles=false",
        "spring.jpa.show-sql=false"
})
class WarehouseOperationsTests {

    private static final String KEY = Base64.getEncoder().encodeToString(SecureRandom.getSeed(48));

    @DynamicPropertySource
    static void jwtSettings(DynamicPropertyRegistry properties) {
        properties.add("jwt.secret", () -> KEY);
    }

    @Autowired private WebApplicationContext context;
    @Autowired private FilterChainProxy security;
    @Autowired private JwtTokenProvider tokens;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private StockOperationsService operations;
    @Autowired private JsonMapper json;
    @Autowired private EntityManager entities;
    @Autowired private PlatformTransactionManager manager;
    private MockMvc mvc;
    private String admin;
    private String sales;

    @BeforeEach
    void setUp() {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("stockflow_final_demo_db");
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        admin = bearer("demo.admin");
        sales = bearer("demo.sales");
    }

    @Test
    @Transactional
    void receivesAndDispatchesMultipleLinesAndReconcilesDashboard() throws Exception {
        long beforeOne = balance(1L,1L);
        long beforeTwo = balance(2L,1L);
        long beforeIn = scalar("SELECT COUNT(*) FROM stock_in");
        long beforeOut = scalar("SELECT COUNT(*) FROM stock_out");
        var inbound = mvc.perform(post("/api/v1/stock-in").header("Authorization",admin).contentType("application/json")
                        .content("""
                                {"warehouseId":1,"supplierId":1,"lines":[
                                  {"productId":1,"quantity":4,"unitPrice":12.50},
                                  {"productId":2,"quantity":3,"unitPrice":10.00}]}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.receipt.totalAmount").value(80))
                .andExpect(jsonPath("$.data.lines.length()").value(2)).andReturn().getResponse().getContentAsString();
        long receiptId = json.readTree(inbound).at("/data/receipt/id").asLong();
        entities.flush();
        assertThat(balance(1,1)).isEqualTo(beforeOne+4);
        assertThat(balance(2,1)).isEqualTo(beforeTwo+3);
        mvc.perform(get("/api/v1/stock-in/{id}",receiptId).header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.lines.length()").value(2));
        mvc.perform(get("/api/v1/stock-in?size=1&warehouseId=1&supplierId=1").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].receipt").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].id").value(receiptId));

        mvc.perform(post("/api/v1/stock-in").header("Authorization",sales).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/stock-out").header("Authorization",sales).contentType("application/json")
                        .content("""
                                {"warehouseId":1,"recipientName":"Test recipient","lines":[
                                  {"productId":1,"quantity":2},{"productId":2,"quantity":1}]}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.lines.length()").value(2));
        entities.flush();
        assertThat(balance(1,1)).isEqualTo(beforeOne+2);
        assertThat(balance(2,1)).isEqualTo(beforeTwo+2);

        mvc.perform(get("/api/v1/inventory?warehouseId=1&productId=1&search=TECH-001").header("Authorization",sales))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].quantity").value(beforeOne+2));
        var dashboard = mvc.perform(get("/api/v1/dashboard?limit=3").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.kpis.totalStockIn").value(beforeIn+1))
                .andExpect(jsonPath("$.data.kpis.totalStockOut").value(beforeOut+1))
                .andExpect(jsonPath("$.data.kpis.totalQuantity").value(scalar("SELECT SUM(quantity) FROM inventory")))
                .andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(dashboard).at("/data/kpis/inventoryValue").decimalValue())
                .isEqualByComparingTo(jdbc.queryForObject("SELECT SUM(i.quantity*p.cost_price) FROM inventory i JOIN products p ON p.id=i.product_id",BigDecimal.class));
        // Real HTTP requests use a fresh persistence context. Keep the transaction for fixture rollback.
        entities.clear();
        mvc.perform(get("/api/v1/products?search=TECH-001&categoryId=1&active=true&sortBy=quantity&size=1")
                        .header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].quantity").value(scalar("SELECT SUM(quantity) FROM inventory WHERE product_id=1")));
    }

    @Test
    void rejectsOversellingAndRollsBackAnEarlierLine() {
        long before = balance(1,1);
        long receipts = scalar("SELECT COUNT(*) FROM stock_out");
        assertThatThrownBy(() -> operations.dispatch(dispatch(List.of(new Line(1L,1,null),
                        new Line(8L,1_000_000,null))),"demo.sales"))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Insufficient stock");
        assertThat(balance(1,1)).isEqualTo(before);
        assertThat(scalar("SELECT COUNT(*) FROM stock_out")).isEqualTo(receipts);
    }

    @Test
    void simultaneousDispatchWaitsForTheProductLock() throws Exception {
        long before = balance(1,1);
        var firstLocked = new CountDownLatch(1);
        var allowRollback = new CountDownLatch(1);
        var secondEntered = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(tx -> {
                tx.setRollbackOnly();
                operations.dispatch(dispatch(List.of(new Line(1L,1,null))),"demo.sales");
                firstLocked.countDown();
                try {
                    if (!allowRollback.await(8,TimeUnit.SECONDS)) throw new IllegalStateException("Test lock timeout");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
            }));
            try {
                assertThat(firstLocked.await(8,TimeUnit.SECONDS)).isTrue();
                var second = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(tx -> {
                    tx.setRollbackOnly();
                    secondEntered.countDown();
                    operations.dispatch(dispatch(List.of(new Line(1L,1,null))),"demo.sales");
                }));
                assertThat(secondEntered.await(4,TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> second.get(350,TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                allowRollback.countDown();
                first.get(5,TimeUnit.SECONDS);
                second.get(5,TimeUnit.SECONDS);
            } finally {
                allowRollback.countDown();
            }
        }
        assertThat(balance(1,1)).isEqualTo(before);
    }

    @Test
    @Transactional
    void catalogAndUserManagementWorkWithoutExposingCredentials() throws Exception {
        long category = create("/api/v1/categories","{\"name\":\"Fixture category\"}");
        long warehouse = create("/api/v1/warehouses","{\"code\":\"TEST-FIXTURE\",\"name\":\"Fixture warehouse\"}");
        long supplier = create("/api/v1/suppliers","{\"name\":\"Fixture supplier\",\"email\":\"fixture@example.test\"}");
        long product = create("/api/v1/products","""
                {"sku":"TEST-FIXTURE","name":"Fixture product","categoryId":%d,"unit":"box","costPrice":10,"sellingPrice":20}
                """.formatted(category));
        mvc.perform(put("/api/v1/products/{id}",product).header("Authorization",admin).contentType("application/json")
                        .content("""
                                {"sku":"TEST-FIXTURE","name":"Fixture product 2","categoryId":%d,"sellingPrice":22}
                                """.formatted(category)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.quantity").value(0));
        mvc.perform(delete("/api/v1/categories/{id}",category).header("Authorization",admin))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/v1/suppliers?search=Fixture&active=true").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(supplier));

        long user = create("/api/v1/users","""
                {"username":"fixture.user","email":"fixture.user@example.test","password":"%s","role":"SALES_STAFF"}
                """.formatted(KEY));
        mvc.perform(put("/api/v1/users/{id}",user).header("Authorization",admin).contentType("application/json")
                        .content("""
                                {"email":"fixture.user@example.test","role":"WAREHOUSE_STAFF","active":false}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.roles[0]").value("WAREHOUSE_STAFF"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
        mvc.perform(get("/api/v1/users?search=fixture.user&active=false&role=WAREHOUSE_STAFF")
                        .header("Authorization",admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(user));
        mvc.perform(get("/api/v1/users").header("Authorization",sales)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/products").header("Authorization",bearer("fixture.user"))).andExpect(status().isUnauthorized());
        for (String path : List.of("/api/v1/products/"+product,"/api/v1/suppliers/"+supplier,
                "/api/v1/warehouses/"+warehouse,"/api/v1/categories/"+category)) {
            mvc.perform(delete(path).header("Authorization",admin)).andExpect(status().isOk());
        }
        entities.flush();
    }

    @Test
    @Transactional
    void rejectsDuplicateWarehouseAndChecksReferencedSupplier() throws Exception {
        mvc.perform(delete("/api/v1/suppliers/1").header("Authorization",admin)).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/warehouses").header("Authorization",admin).contentType("application/json")
                        .content("{\"code\":\"HN-CENTRAL\",\"name\":\"Duplicate\"}"))
                .andExpect(status().isConflict());
    }

    private long create(String url, String body) throws Exception {
        JsonNode response = json.readTree(mvc.perform(post(url).header("Authorization",admin)
                        .contentType("application/json").content(body)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.password").doesNotExist()).andReturn().getResponse().getContentAsString());
        return response.at("/data/id").asLong();
    }

    private StockReceiptRequest dispatch(List<Line> lines) {
        return new StockReceiptRequest(1L,null,"Test recipient",null,lines);
    }

    private long balance(long product, long warehouse) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM inventory WHERE product_id=? AND warehouse_id=?",
                Long.class,product,warehouse);
    }

    private long scalar(String sql) {
        return jdbc.queryForObject(sql,Long.class);
    }

    private String bearer(String name) {
        return "Bearer " + tokens.generateToken(UsernamePasswordAuthenticationToken.unauthenticated(name,null));
    }
}
