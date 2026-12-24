package com.example.stockflow;

import com.example.stockflow.security.DataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:mysql://127.0.0.1:3306/stockflow_final_demo_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&readOnlyPropagatesToServer=false",
		"spring.datasource.hikari.connection-init-sql=SET SESSION TRANSACTION READ ONLY",
		"spring.jpa.hibernate.ddl-auto=none",
		"spring.sql.init.mode=never",
		"app.seed-roles=false"
})
class StockflowApplicationTests {

	private static final String TEST_KEY = Base64.getEncoder().encodeToString(SecureRandom.getSeed(48));

	@DynamicPropertySource
	static void jwtSettings(DynamicPropertyRegistry properties) {
		properties.add("jwt.secret", () -> TEST_KEY);
	}

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	void contextLoads() {
		assertThat(jdbcTemplate.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("stockflow_final_demo_db");
		assertThat(jdbcTemplate.queryForObject("SELECT @@session.transaction_read_only", Integer.class)).isEqualTo(1);
		assertThat(applicationContext.getBeansOfType(DataInitializer.class)).isEmpty();
	}

}
