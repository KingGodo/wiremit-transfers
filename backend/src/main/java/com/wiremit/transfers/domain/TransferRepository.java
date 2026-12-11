package com.wiremit.transfers.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

	@Override
	@EntityGraph(attributePaths = { "customer", "recipient" })
	Optional<Transfer> findById(Long id);

	@EntityGraph(attributePaths = { "customer", "recipient" })
	Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

	@EntityGraph(attributePaths = { "customer", "recipient" })
	List<Transfer> findAllByOrderByCreatedAtDescIdDesc();

	@EntityGraph(attributePaths = { "customer", "recipient" })
	List<Transfer> findByCustomer_IdOrderByCreatedAtDescIdDesc(Long customerId);

	@EntityGraph(attributePaths = { "customer", "recipient" })
	List<Transfer> findByCustomer_IdAndStatusOrderByCreatedAtDescIdDesc(Long customerId, TransferStatus status);

}
