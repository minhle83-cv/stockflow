package com.example.stockflow;

import com.example.stockflow.controller.AuthController;
import com.example.stockflow.controller.CategoryController;
import com.example.stockflow.controller.InventoryTransactionController;
import com.example.stockflow.controller.ProductController;
import com.example.stockflow.controller.WarehouseController;
import com.example.stockflow.dto.TransactionResponse;
import com.example.stockflow.dto.WarehouseDTO;
import com.example.stockflow.entity.TransactionType;
import com.example.stockflow.entity.Role;
import com.example.stockflow.entity.User;
import com.example.stockflow.exception.GlobalExceptionHandler;
import com.example.stockflow.repository.CategoryRepository;
import com.example.stockflow.repository.WarehouseReadRepository;
import com.example.stockflow.repository.ProductRepository;
import com.example.stockflow.repository.RoleRepository;
import com.example.stockflow.repository.UserRepository;
import com.example.stockflow.security.CustomUserDetailsService;
import com.example.stockflow.security.JwtTokenProvider;
import com.example.stockflow.security.SecurityConfig;
import com.example.stockflow.service.AuthService;
import com.example.stockflow.service.CategoryService;
import com.example.stockflow.service.InventoryTransactionService;
import com.example.stockflow.service.ProductService;
import com.example.stockflow.service.WarehouseService;
import com.example.stockflow.service.StockOperationsService;
import com.example.stockflow.service.WarehouseQueryService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(BackendApiTests.Config.class)
class BackendApiTests {

    private static final String KEY = Base64.getEncoder().encodeToString(SecureRandom.getSeed(48));
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String WAREHOUSE_BODY = """
            {"name":"Demo Warehouse","code":"DEMO"}
            """;

    @Autowired private WebApplicationContext context;
    @Autowired private FilterChainProxy security;
    @Autowired private JwtTokenProvider tokens;
    @Autowired private PasswordEncoder encoder;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private ProductRepository products;
    @Autowired private CategoryRepository categories;
    @Autowired private InventoryTransactionService transactions;
    @Autowired private WarehouseService warehouses;

    private MockMvc mvc;

    @BeforeEach
    void prepare() {
        reset(users, roles, products, categories, transactions, warehouses);
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        account("admin", true, "ROLE_ADMIN", "ADMIN");
        account("warehouse", true, "WAREHOUSE_STAFF");
        account("sales", true, "ROLE_SALES_STAFF");
        account("user", true, "ROLE_USER");
        account("inactive", false, "ADMIN");
    }

    @Test
    void missingInvalidExpiredAndInactiveTokensAreUnauthorized() throws Exception {
        String expired = Jwts.builder().subject("admin")
                .expiration(Date.from(Instant.now().minusSeconds(30)))
                .signWith(Keys.hmacShaKeyFor(KEY.getBytes(StandardCharsets.UTF_8))).compact();
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        String noExpiry = Jwts.builder().subject("admin")
                .signWith(Keys.hmacShaKeyFor(KEY.getBytes(StandardCharsets.UTF_8))).compact();
        for (String credential : List.of("Bearer broken", "Bearer " + expired, "Bearer " + noExpiry,
                bearer("inactive"), bearer("deleted"))) {
            mvc.perform(get("/api/v1/products").header("Authorization", credential))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        }
        verifyNoInteractions(products);
    }

    @Test
    void loginUsesBcryptAndNormalizesLegacyRoles() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.roles.length()").value(1))
                .andExpect(jsonPath("$.data.roles[0]").value("ADMIN"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("inactive")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"incorrect\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void registrationIgnoresRequestedRolesAndHashesPassword() throws Exception {
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(Role.builder().name("ROLE_USER").build()));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username":"new-user","email":"new@example.test","password":"%s","roleId":99,
                         "roles":["ADMIN"],"isActive":false}
                        """.formatted(PASSWORD)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(201));
        var saved = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRoles()).extracting(Role::getName).containsExactly("ROLE_USER");
        assertThat(saved.getValue().getIsActive()).isTrue();
        assertThat(saved.getValue().getPassword()).isNotEqualTo(PASSWORD);
        assertThat(encoder.matches(PASSWORD, saved.getValue().getPassword())).isTrue();
    }

    @Test
    void appliesWarehouseAndSalesRoleMatrix() throws Exception {
        when(warehouses.createWarehouse(any())).thenReturn(WarehouseDTO.builder().id(1L).build());
        for (String name : List.of("user", "sales")) {
            mvc.perform(post("/api/v1/warehouses").header("Authorization", bearer(name))
                    .contentType(MediaType.APPLICATION_JSON).content(WAREHOUSE_BODY))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        }
        mvc.perform(post("/api/v1/warehouses").header("Authorization", bearer("warehouse"))
                        .contentType(MediaType.APPLICATION_JSON).content(WAREHOUSE_BODY))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(201));
        mvc.perform(delete("/api/v1/warehouses/1").header("Authorization", bearer("warehouse")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/warehouses/1").header("Authorization", bearer("admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(200));

        when(transactions.createTransaction(any(), anyString())).thenReturn(TransactionResponse.builder().id(1L).build());
        mvc.perform(transaction("sales", "IMPORT"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(transaction("user", "EXPORT"))
                .andExpect(status().isForbidden());
        mvc.perform(transaction("sales", "EXPORT"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(201));
        mvc.perform(transaction("warehouse", "IMPORT"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(201));
        verify(transactions, times(2)).createTransaction(any(), anyString());
    }

    @Test
    void validatesFieldsParametersAndPagination() throws Exception {
        mvc.perform(post("/api/v1/products").header("Authorization", bearer("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":" ","name":"Widget","quantity":-1,"categoryId":0,"price":100000000}
                                """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.data.sku").exists()).andExpect(jsonPath("$.data.categoryId").exists())
                .andExpect(jsonPath("$.data.quantity").exists()).andExpect(jsonPath("$.data.price").exists());
        mvc.perform(get("/api/v1/products/0").header("Authorization", bearer("user")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.data.id").exists());

        for (String query : List.of("size=101", "page=-1", "sortBy=description", "sortDir=random", "size=word")) {
            mvc.perform(get("/api/v1/products?" + query).header("Authorization", bearer("user")))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        when(products.searchProducts(eq("widget"), eq(3L), isNull(), any())).thenAnswer(call -> {
            Pageable pageable = call.getArgument(3);
            assertThat(pageable.getPageNumber()).isEqualTo(1);
            assertThat(pageable.getSort().stream().map(order -> order.getProperty()).toList())
                    .containsExactly("name", "id");
            return new PageImpl<>(List.of(), pageable, 5);
        });
        mvc.perform(get("/api/v1/products?search=widget&categoryId=3&page=1&size=2&sortBy=name")
                        .header("Authorization", bearer("user")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(5))
                .andExpect(jsonPath("$.data.totalPages").value(3));
    }

    @Test
    void transactionPaginationPassesFiltersAndUsesStableOrder() {
        WarehouseReadRepository repository = mock(WarehouseReadRepository.class);
        var service = new InventoryTransactionService(mock(StockOperationsService.class), repository, mock(WarehouseQueryService.class));
        when(repository.movements(eq(8L), isNull(), eq(TransactionType.EXPORT), any())).thenAnswer(call -> {
            Pageable pageable = call.getArgument(3);
            assertThat(pageable.getPageSize()).isEqualTo(20);
            assertThat(pageable.getSort().getOrderFor("createdAt").isDescending()).isTrue();
            assertThat(pageable.getSort().getOrderFor("id")).isNotNull();
            return Page.empty(pageable);
        });
        assertThat(service.getTransactionsPaged(8L, null, TransactionType.EXPORT, 0, 20, "createdAt", "desc"))
                .isEmpty();
        verify(repository).movements(eq(8L), isNull(), eq(TransactionType.EXPORT), any());
    }

    @Test
    void returnsSafeNotFoundConflictAndUnexpectedErrors() throws Exception {
        mvc.perform(get("/api/v1/categories/999").header("Authorization", bearer("user")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        when(categories.existsByName("Tools")).thenReturn(true);
        mvc.perform(post("/api/v1/categories").header("Authorization", bearer("warehouse"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Tools\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        when(warehouses.createWarehouse(any())).thenThrow(new DataIntegrityViolationException("internal SQL fixture"));
        mvc.perform(post("/api/v1/warehouses").header("Authorization", bearer("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(WAREHOUSE_BODY))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("The operation conflicts with existing data"));
        when(products.findById(9L)).thenThrow(new IllegalStateException("internal diagnostics fixture"));
        mvc.perform(get("/api/v1/products/9").header("Authorization", bearer("admin")))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"));
    }

    private void account(String name, boolean active, String... roleNames) {
        User.UserBuilder builder = User.builder().username(name).password(encoder.encode(PASSWORD)).isActive(active);
        for (String role : roleNames) {
            builder.role(Role.builder().name(role).build());
        }
        when(users.findByUsername(name)).thenReturn(Optional.of(builder.build()));
    }

    private String bearer(String name) {
        return "Bearer " + tokens.generateToken(UsernamePasswordAuthenticationToken.unauthenticated(name, null));
    }

    private String loginBody(String name) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(name, PASSWORD);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder transaction(String name, String type) {
        return post("/api/v1/transactions").header("Authorization", bearer(name))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":1,\"type\":\"%s\",\"quantity\":2}".formatted(type));
    }

    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, CustomUserDetailsService.class, AuthService.class, ProductService.class,
            CategoryService.class, AuthController.class, ProductController.class, CategoryController.class,
            InventoryTransactionController.class, WarehouseController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean JwtTokenProvider tokens() { return new JwtTokenProvider(KEY, 60_000); }
        @Bean UserRepository users() { return mock(UserRepository.class); }
        @Bean RoleRepository roles() { return mock(RoleRepository.class); }
        @Bean ProductRepository products() { return mock(ProductRepository.class); }
        @Bean CategoryRepository categories() { return mock(CategoryRepository.class); }
        @Bean InventoryTransactionService transactions() { return mock(InventoryTransactionService.class); }
        @Bean WarehouseService warehouses() { return mock(WarehouseService.class); }
    }
}
