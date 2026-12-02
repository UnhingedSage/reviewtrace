package com.reviewtrace;

import com.reviewtrace.common.DatabaseHealthService;
import com.reviewtrace.common.HealthController;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessResourceFailureException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DatabaseHealthServiceTest {
    @Test void unavailableDatabaseReturns503() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT 1", Integer.class)).thenThrow(new DataAccessResourceFailureException("test failure"));
        var response = new HealthController(new DatabaseHealthService(jdbc)).health();
        assertEquals(503, response.getStatusCode().value());
        assertEquals("DOWN", response.getBody().get("status"));
    }
}
