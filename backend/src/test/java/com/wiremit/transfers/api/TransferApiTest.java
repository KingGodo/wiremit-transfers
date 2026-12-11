package com.wiremit.transfers.api;

import static com.jayway.jsonpath.JsonPath.read;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.wiremit.transfers.PostgresTestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
@Transactional
class TransferApiTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void healthReportsOkWhenTheDatabaseIsUp() throws Exception {
		mockMvc.perform(get("/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ok"));
	}

	@Test
	void createsAPendingTransfer() throws Exception {
		mockMvc.perform(post("/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":1,"amount":100.00}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.customerId").value(1))
				.andExpect(jsonPath("$.customerName").value("Tariro Moyo"))
				.andExpect(jsonPath("$.recipientId").value(1))
				.andExpect(jsonPath("$.recipientName").value("Amina Hassan"))
				.andExpect(jsonPath("$.amount").value(100.00))
				.andExpect(jsonPath("$.fee").value(3.00))
				.andExpect(jsonPath("$.total").value(103.00))
				.andExpect(jsonPath("$.status").value("PENDING"));
	}

	@Test
	void appliesTheMinimumFee() throws Exception {
		mockMvc.perform(post("/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":2,"amount":50.00}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.fee").value(2.00))
				.andExpect(jsonPath("$.total").value(52.00))
				.andExpect(jsonPath("$.status").value("PENDING"));
	}

	@Test
	void rejectsAnAmountBelowTheMinimum() throws Exception {
		mockMvc.perform(post("/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":1,"amount":9.99}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value(containsString("between 10.00 and 1000.00")));
	}

	@Test
	void rejectsAnAmountAboveTheMaximum() throws Exception {
		mockMvc.perform(post("/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":1,"amount":1000.01}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("between 10.00 and 1000.00")));
	}

	@Test
	void rejectsARecipientThatBelongsToSomeoneElse() throws Exception {
		mockMvc.perform(post("/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":3,"amount":100.00}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Recipient does not belong to this customer"));
	}

	@Test
	void rejectsAMissingCustomer() throws Exception {
		mockMvc.perform(post("/transfers")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":99,"recipientId":1,"amount":100.00}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Customer does not exist"));
	}

	@Test
	void returnsOneTransfer() throws Exception {
		mockMvc.perform(get("/transfers/3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(3))
				.andExpect(jsonPath("$.status").value("PAID"))
				.andExpect(jsonPath("$.amount").value(200.00))
				.andExpect(jsonPath("$.fee").value(6.00))
				.andExpect(jsonPath("$.customerName").value("Tariro Moyo"));
	}

	@Test
	void returns404WhenTheTransferDoesNotExist() throws Exception {
		mockMvc.perform(get("/transfers/99999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Transfer not found"));
	}

	@Test
	void cancelsAPendingTransfer() throws Exception {
		mockMvc.perform(patch("/transfers/1/cancel"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.status").value("CANCELLED"));

		mockMvc.perform(get("/transfers/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));
	}

	@Test
	void refusesToCancelATransferThatIsNotPending() throws Exception {
		mockMvc.perform(patch("/transfers/3/cancel"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Only a PENDING transfer can be cancelled"));
	}

	@Test
	void returns404WhenCancellingAMissingTransfer() throws Exception {
		mockMvc.perform(patch("/transfers/99999/cancel"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Transfer not found"));
	}

	@Test
	void marksAPendingTransferPaid() throws Exception {
		mockMvc.perform(patch("/transfers/2/pay"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(2))
				.andExpect(jsonPath("$.status").value("PAID"));

		mockMvc.perform(get("/transfers/2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAID"));
	}

	@Test
	void refusesToMarkATransferPaidWhenItIsNotPending() throws Exception {
		mockMvc.perform(patch("/transfers/3/pay"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Only a PENDING transfer can be marked paid"));
	}

	@Test
	void returns404WhenMarkingAMissingTransferPaid() throws Exception {
		mockMvc.perform(patch("/transfers/99999/pay"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Transfer not found"));
	}

	@Test
	void marksAPendingTransferFailed() throws Exception {
		mockMvc.perform(patch("/transfers/1/fail"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.status").value("FAILED"));

		mockMvc.perform(get("/transfers/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FAILED"));
	}

	@Test
	void refusesToMarkATransferFailedWhenItIsNotPending() throws Exception {
		mockMvc.perform(patch("/transfers/3/fail"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Only a PENDING transfer can be marked failed"));
	}

	@Test
	void returns404WhenMarkingAMissingTransferFailed() throws Exception {
		mockMvc.perform(patch("/transfers/99999/fail"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Transfer not found"));
	}

	@Test
	void returnsTheOriginalTransferWhenTheIdempotencyKeyIsReused() throws Exception {
		String body = """
				{"customerId":1,"recipientId":1,"amount":80.00}
				""";
		String created = mockMvc.perform(post("/transfers")
				.header("Idempotency-Key", "retry-1")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.fee").value(2.40))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		Integer id = read(created, "$.id");

		mockMvc.perform(post("/transfers")
				.header("Idempotency-Key", "retry-1")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.amount").value(80.00));

		mockMvc.perform(get("/transfers"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(11));
	}

	@Test
	void rejectsAReusedIdempotencyKeyForADifferentAmount() throws Exception {
		mockMvc.perform(post("/transfers")
				.header("Idempotency-Key", "retry-2")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":1,"amount":80.00}
						"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/transfers")
				.header("Idempotency-Key", "retry-2")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"customerId":1,"recipientId":1,"amount":90.00}
						"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Idempotency-Key was already used for a different transfer"));
	}

	@Test
	void listsEveryTransferNewestFirst() throws Exception {
		mockMvc.perform(get("/transfers"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(10))
				.andExpect(jsonPath("$[0].id").value(2))
				.andExpect(jsonPath("$[1].id").value(1))
				.andExpect(jsonPath("$[9].id").value(8))
				.andExpect(jsonPath("$[0].customerName").value("Tariro Moyo"));
	}

	@Test
	void listsACustomersTransfersNewestFirst() throws Exception {
		mockMvc.perform(get("/customers/1/transfers").param("status", "PENDING"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(2))
				.andExpect(jsonPath("$[1].id").value(1))
				.andExpect(jsonPath("$[0].status").value("PENDING"));
	}

	@Test
	void rejectsAnUnknownStatusFilter() throws Exception {
		mockMvc.perform(get("/customers/1/transfers").param("status", "HOLD"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("status must be PENDING, PAID, FAILED, or CANCELLED"));
	}

	@Test
	void returns404WhenListingTransfersForAMissingCustomer() throws Exception {
		mockMvc.perform(get("/customers/99/transfers"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Customer not found"));
	}

	@Test
	void returnsAnEmptyListWhenTheCustomerHasNeverSent() throws Exception {
		mockMvc.perform(get("/customers/3/transfers"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

}
