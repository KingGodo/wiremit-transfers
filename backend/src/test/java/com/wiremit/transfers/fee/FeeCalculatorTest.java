package com.wiremit.transfers.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FeeCalculatorTest {

	@ParameterizedTest
	@CsvSource({
			"10.00, 2.00",
			"50.00, 2.00",
			"66.49, 2.00",
			"66.66, 2.00",
			"66.67, 2.00",
			"80.00, 2.40",
			"100.00, 3.00",
			"1000.00, 30.00"
	})
	void chargesThreePercentAndNeverLessThanTwoDollars(String amount, String expectedFee) {
		BigDecimal fee = FeeCalculator.calculateFee(new BigDecimal(amount));

		assertThat(fee).isEqualTo(new BigDecimal(expectedFee));
	}

	@Test
	void rejectsAMissingAmount() {
		assertThatThrownBy(() -> FeeCalculator.calculateFee(null))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("amount is required");
	}

}
