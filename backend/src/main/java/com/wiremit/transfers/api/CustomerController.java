package com.wiremit.transfers.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.wiremit.transfers.service.TransferService;

@RestController
public class CustomerController {

	private final TransferService transfers;

	public CustomerController(TransferService transfers) {
		this.transfers = transfers;
	}

	@GetMapping("/customers/{id}/transfers")
	public List<TransferResponse> list(@PathVariable Long id, @RequestParam(required = false) String status) {
		return transfers.listForCustomer(id, status);
	}

}
