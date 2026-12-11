package com.wiremit.transfers.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.wiremit.transfers.service.TransferService;

import jakarta.validation.Valid;

@RestController
public class TransferController {

	private final TransferService transfers;

	public TransferController(TransferService transfers) {
		this.transfers = transfers;
	}

	@PostMapping("/transfers")
	@ResponseStatus(HttpStatus.CREATED)
	public TransferResponse create(@Valid @RequestBody CreateTransferRequest request) {
		return transfers.create(request);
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

}
