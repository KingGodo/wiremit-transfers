package com.wiremit.transfers.api;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record CreateTransferRequest(
		@NotNull(message = "is required") Long customerId,
		@NotNull(message = "is required") Long recipientId,
		@NotNull(message = "is required")
		@DecimalMin(value = "10.00", message = "must be between 10.00 and 1000.00")
		@DecimalMax(value = "1000.00", message = "must be between 10.00 and 1000.00")
		@Digits(integer = 4, fraction = 2, message = "must have at most 2 decimal places")
		BigDecimal amount) {

}
