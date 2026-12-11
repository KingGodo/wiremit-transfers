package com.wiremit.transfers.service;

import com.wiremit.transfers.api.TransferResponse;

public record CreateOutcome(TransferResponse transfer, boolean created) {
}
