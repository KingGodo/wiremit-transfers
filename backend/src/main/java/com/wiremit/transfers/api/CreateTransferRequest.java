package com.wiremit.transfers.api;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record CreateTransferRequest(
		@NotNull(message = "is required")
		@Schema(description = "Existing customer. 1 is Tariro Moyo.", example = "1")
		Long customerId,
		@NotNull(message = "is required")
		@Schema(description = "Recipient saved by that customer. 1 is Amina Hassan, who belongs to customer 1.", example = "1")
		Long recipientId,
		@NotNull(message = "is required")
		@DecimalMin(value = "10.00", message = "must be between 10.00 and 1000.00")
		@DecimalMax(value = "1000.00", message = "must be between 10.00 and 1000.00")
		@Digits(integer = 4, fraction = 2, message = "must have at most 2 decimal places")
		@Schema(description = "USD amount from 10.00 to 1000.00.", example = "100.00")
		BigDecimal amount) {

}
