package com.anime.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class DatabaseIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void shouldUseH2Database() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String url = connection.getMetaData().getURL();

            System.out.println("Database URL: " + url);

            assertTrue(url.startsWith("jdbc:h2:mem:"));
        }
    }
}