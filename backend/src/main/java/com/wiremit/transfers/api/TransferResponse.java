package com.wiremit.transfers.api;

import java.math.BigDecimal;
import java.time.Instant;

import com.wiremit.transfers.domain.Transfer;
import com.wiremit.transfers.domain.TransferStatus;

public record TransferResponse(
		Long id,
		Long customerId,
		String customerName,
		Long recipientId,
		String recipientName,
		BigDecimal amount,
		BigDecimal fee,
		BigDecimal total,
		TransferStatus status,
		Instant createdAt) {

	public static TransferResponse from(Transfer transfer) {
		return new TransferResponse(
				transfer.getId(),
				transfer.getCustomer().getId(),
				transfer.getCustomer().getName(),
				transfer.getRecipient().getId(),
				transfer.getRecipient().getName(),
				transfer.getAmount(),
				transfer.getFee(),
				transfer.getTotal(),
				transfer.getStatus(),
				transfer.getCreatedAt());
	}

}
