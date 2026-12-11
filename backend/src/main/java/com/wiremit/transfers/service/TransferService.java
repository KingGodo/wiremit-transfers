package com.wiremit.transfers.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.wiremit.transfers.api.CreateTransferRequest;
import com.wiremit.transfers.api.TransferResponse;
import com.wiremit.transfers.domain.CustomerRepository;
import com.wiremit.transfers.domain.Recipient;
import com.wiremit.transfers.domain.RecipientRepository;
import com.wiremit.transfers.domain.Transfer;
import com.wiremit.transfers.domain.TransferRepository;
import com.wiremit.transfers.domain.TransferStatus;
import com.wiremit.transfers.error.BadRequestException;
import com.wiremit.transfers.error.ConflictException;
import com.wiremit.transfers.error.NotFoundException;
import com.wiremit.transfers.fee.FeeCalculator;

@Service
@Transactional(readOnly = true)
public class TransferService {

	private final CustomerRepository customers;

	private final RecipientRepository recipients;

	private final TransferRepository transfers;

	public TransferService(CustomerRepository customers, RecipientRepository recipients, TransferRepository transfers) {
		this.customers = customers;
		this.recipients = recipients;
		this.transfers = transfers;
	}

	@Transactional
	public TransferResponse create(CreateTransferRequest request) {
		if (!customers.existsById(request.customerId())) {
			throw new BadRequestException("Customer does not exist");
		}
		Recipient recipient = recipients.findById(request.recipientId())
				.orElseThrow(() -> new BadRequestException("Recipient does not exist"));
		if (!recipient.getCustomer().getId().equals(request.customerId())) {
			throw new BadRequestException("Recipient does not belong to this customer");
		}

		BigDecimal amount = money(request.amount());
		BigDecimal fee = FeeCalculator.calculateFee(amount);
		BigDecimal total = amount.add(fee);
		Transfer transfer = transfers.save(Transfer.pending(recipient.getCustomer(), recipient, amount, fee, total));
		return TransferResponse.from(transfer);
	}

	public TransferResponse get(Long id) {
		return TransferResponse.from(findTransfer(id));
	}

	@Transactional
	public TransferResponse cancel(Long id) {
		Transfer transfer = findTransfer(id);
		if (transfer.getStatus() != TransferStatus.PENDING) {
			throw new ConflictException("Only a PENDING transfer can be cancelled");
		}
		transfer.markCancelled();
		return TransferResponse.from(transfer);
	}

	@Transactional
	public TransferResponse markPaid(Long id) {
		Transfer transfer = findTransfer(id);
		if (transfer.getStatus() != TransferStatus.PENDING) {
			throw new ConflictException("Only a PENDING transfer can be marked paid");
		}
		transfer.markPaid();
		return TransferResponse.from(transfer);
	}

	public List<TransferResponse> listAll() {
		return transfers.findAllByOrderByCreatedAtDescIdDesc().stream().map(TransferResponse::from).toList();
	}

	public List<TransferResponse> listForCustomer(Long customerId, String status) {
		if (!customers.existsById(customerId)) {
			throw new NotFoundException("Customer not found");
		}
		TransferStatus filter = parseStatus(status);
		List<Transfer> rows = filter == null
				? transfers.findByCustomer_IdOrderByCreatedAtDescIdDesc(customerId)
				: transfers.findByCustomer_IdAndStatusOrderByCreatedAtDescIdDesc(customerId, filter);
		return rows.stream().map(TransferResponse::from).toList();
	}

	private Transfer findTransfer(Long id) {
		return transfers.findById(id).orElseThrow(() -> new NotFoundException("Transfer not found"));
	}

	private TransferStatus parseStatus(String status) {
		if (status == null || status.isBlank()) {
			return null;
		}
		try {
			return TransferStatus.valueOf(status);
		}
		catch (IllegalArgumentException exception) {
			throw new BadRequestException("status must be PENDING, PAID, FAILED, or CANCELLED");
		}
	}

	private BigDecimal money(BigDecimal amount) {
		try {
			return amount.setScale(2, RoundingMode.UNNECESSARY);
		}
		catch (ArithmeticException exception) {
			throw new BadRequestException("amount must have at most 2 decimal places");
		}
	}

}
