package com.wiremit.transfers.fee;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Wiremit's fee is 3% of the amount, and never less than USD 2.00.
 * Money stays in decimal cents. Half-up matches what a cashier does with a half cent.
 */
public final class FeeCalculator {

	public static final BigDecimal RATE = new BigDecimal("0.03");

	public static final BigDecimal MINIMUM_FEE = new BigDecimal("2.00");

	private FeeCalculator() {
	}

	public static BigDecimal calculateFee(BigDecimal amount) {
		if (amount == null) {
			throw new IllegalArgumentException("amount is required");
		}
		BigDecimal percentage = amount.multiply(RATE).setScale(2, RoundingMode.HALF_UP);
		return percentage.max(MINIMUM_FEE);
	}

}
