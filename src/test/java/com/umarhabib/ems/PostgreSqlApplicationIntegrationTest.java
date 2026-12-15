package com.umarhabib.ems;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class PostgreSqlApplicationIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", () -> "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
        registry.add("app.jwt.expiration-ms", () -> "3600000");
    }

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired ObjectMapper objectMapper;

    @Test
    void appliesAllFlywayMigrationsAndEnforcesEmployeeRolePermissions() throws Exception {
        Integer tableCount = jdbcTemplate.queryForObject("""
            select count(*) from information_schema.tables
            where table_schema = 'public'
              and table_name in ('departments','employees','users','projects','tasks','attendance_records','leave_requests')
            """, Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(7, tableCount);

        Integer employeeUserLinkColumn = jdbcTemplate.queryForObject("""
            select count(*) from information_schema.columns
            where table_schema = 'public' and table_name = 'employees' and column_name = 'user_id'
            """, Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(1, employeeUserLinkColumn);

        String response = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"integration@example.com\",\"password\":\"a-strong-password\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("EMPLOYEE"))
            .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        String token = json.get("accessToken").asText();
        mockMvc.perform(get("/api/v1/projects").header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/me/profile").header("Authorization", "Bearer " + token))
            .andExpect(status().isNotFound());
    }
}
