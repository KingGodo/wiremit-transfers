package com.wiremit.transfers.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class HealthControllerTest {

	@Mock
	private DataSource dataSource;

	@Mock
	private Connection connection;

	@Test
	void reportsAnErrorWhenTheDatabaseCannotBeReached() throws Exception {
		when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));

		ResponseEntity<Map<String, String>> response = new HealthController(dataSource).health();

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
		assertThat(response.getBody()).containsEntry("status", "error");
		assertThat(response.getBody()).containsEntry("message", "Database is not reachable");
	}

	@Test
	void reportsAnErrorWhenTheConnectionIsNotValid() throws Exception {
		when(dataSource.getConnection()).thenReturn(connection);
		when(connection.isValid(2)).thenReturn(false);

		ResponseEntity<Map<String, String>> response = new HealthController(dataSource).health();

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
		assertThat(response.getBody()).containsEntry("status", "error");
	}

}
