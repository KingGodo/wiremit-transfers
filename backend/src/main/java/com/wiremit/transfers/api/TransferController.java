package com.wiremit.transfers.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.wiremit.transfers.service.CreateOutcome;
import com.wiremit.transfers.service.TransferService;

import jakarta.validation.Valid;

@RestController
public class TransferController {

	private final TransferService transfers;

	public TransferController(TransferService transfers) {
		this.transfers = transfers;
	}

	@PostMapping("/transfers")
	public ResponseEntity<TransferResponse> create(@Valid @RequestBody CreateTransferRequest request,
			@RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
		CreateOutcome outcome = transfers.create(request, idempotencyKey);
		HttpStatus status = outcome.created() ? HttpStatus.CREATED : HttpStatus.OK;
		return ResponseEntity.status(status).body(outcome.transfer());
	}

	@GetMapping("/transfers")
	public List<TransferResponse> list() {
		return transfers.listAll();
	}

	@GetMapping("/transfers/{id}")
	public TransferResponse get(@PathVariable Long id) {
		return transfers.get(id);
	}

	@PatchMapping("/transfers/{id}/cancel")
	public TransferResponse cancel(@PathVariable Long id) {
		return transfers.cancel(id);
	}

	@PatchMapping("/transfers/{id}/pay")
	public TransferResponse markPaid(@PathVariable Long id) {
		return transfers.markPaid(id);
	}

	@PatchMapping("/transfers/{id}/fail")
	public TransferResponse markFailed(@PathVariable Long id) {
		return transfers.markFailed(id);
	}

}
