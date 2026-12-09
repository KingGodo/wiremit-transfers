package com.wiremit.transfers.api;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

	private final DataSource dataSource;

	public HealthController(DataSource dataSource) {
		this.dataSource = dataSource;
	}

	@GetMapping("/health")
	public ResponseEntity<Map<String, String>> health() {
		try (Connection connection = dataSource.getConnection()) {
			if (!connection.isValid(2)) {
				return unavailable();
			}
		}
		catch (SQLException exception) {
			return unavailable();
		}
		return ResponseEntity.ok(Map.of("status", "ok"));
	}

	private ResponseEntity<Map<String, String>> unavailable() {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("status", "error", "message", "Database is not reachable"));
	}

}
