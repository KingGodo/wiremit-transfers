package com.wiremit.transfers.domain;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transfers")
public class Transfer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "customer_id", nullable = false)
	private Customer customer;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "recipient_id", nullable = false)
	private Recipient recipient;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal fee;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal total;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TransferStatus status;

	@Column(name = "idempotency_key", length = 80)
	private String idempotencyKey;

	@JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Transfer() {
	}

	public static Transfer pending(Customer customer, Recipient recipient, BigDecimal amount, BigDecimal fee,
			BigDecimal total, String idempotencyKey) {
		Transfer transfer = new Transfer();
		transfer.customer = customer;
		transfer.recipient = recipient;
		transfer.amount = amount;
		transfer.fee = fee;
		transfer.total = total;
		transfer.status = TransferStatus.PENDING;
		transfer.idempotencyKey = idempotencyKey;
		transfer.createdAt = Instant.now();
		return transfer;
	}

	public void markCancelled() {
		this.status = TransferStatus.CANCELLED;
	}

	public void markPaid() {
		this.status = TransferStatus.PAID;
	}

	public void markFailed() {
		this.status = TransferStatus.FAILED;
	}

	public Long getId() {
		return id;
	}

	public Customer getCustomer() {
		return customer;
	}

	public Recipient getRecipient() {
		return recipient;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public BigDecimal getFee() {
		return fee;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public TransferStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
