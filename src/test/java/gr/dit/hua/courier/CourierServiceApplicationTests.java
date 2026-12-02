package gr.dit.hua.courier;

import gr.dit.hua.courier.core.model.DeliveryStatus;
import gr.dit.hua.courier.core.repository.DeliveryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the Courier REST API.
 * The test configuration uses dedicated credentials and an in-memory
 * database so the tests do not depend on the local .env file or database.
 */
@SpringBootTest(properties = {
		// Credentials used only by these tests.
		"spring.security.user.name=test-courier",
		"spring.security.user.password=test-password",

		// Separate in-memory database for the test application context.
		"spring.datasource.url=jdbc:h2:mem:courier-tests;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CourierServiceApplicationTests {

	private static final String USERNAME = "test-courier";
	private static final String PASSWORD = "test-password";
	private static final String API = "/api/v1/deliveries";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private DeliveryRepository deliveryRepository;

	/**
	 * Verifies that a client without HTTP Basic credentials cannot access
	 * an endpoint that retrieves a delivery.
	 *
	 * @throws Exception if the mock HTTP request fails
	 */
	@Test
	void rejectsRequestWithoutCredentials() throws Exception {mockMvc.perform(get(API + "/TRK-UNKNOWN")).andExpect(status().isUnauthorized());}

	/**
	 * Creates a delivery using valid credentials, then retrieves it by its
	 * tracking ID and verifies that the response contains that ID.
	 *
	 * @throws Exception if either mock HTTP request fails
	 */
	@Test
	void createsAndRetrievesDelivery() throws Exception {
		String key = newKey();
		String trackingId = createDelivery(key, "Address test");

		MvcResult result = mockMvc.perform(
						get(API + "/" + trackingId)
								.with(httpBasic(USERNAME, PASSWORD)))
				.andExpect(status().isOk())
				.andReturn();

		assertTrue(result.getResponse().getContentAsString().contains(trackingId));
	}

	/**
	 * Verifies that an authenticated request for a tracking ID that does not
	 * exist returns HTTP 404 Not Found.
	 *
	 * @throws Exception if the mock HTTP request fails
	 */
	@Test
	void unknownTrackingIdReturnsNotFound() throws Exception {mockMvc.perform(get(API + "/TRK-UNKNOWN").with(httpBasic(USERNAME, PASSWORD))).andExpect(status().isNotFound());}

	/**
	 * Creates a delivery in PENDING status, tries to mark it delivered
	 * directly, and verifies that the API returns 409 and leaves its status
	 * unchanged.
	 *
	 * @throws Exception if the mock HTTP request fails
	 */
	@Test
	void cannotDeliverDirectlyFromPending() throws Exception {
		String key = newKey();
		String trackingId = createDelivery(key, "Address test");

		mockMvc.perform(
						post(API + "/" + trackingId + "/deliver")
								.with(httpBasic(USERNAME, PASSWORD)))
				.andExpect(status().isConflict());

		assertEquals(
				DeliveryStatus.PENDING,
				deliveryRepository.findByTrackingId(trackingId).orElseThrow().getStatus()
		);
	}

	/**
	 * Moves a delivery through the valid intermediate states and verifies
	 * that the final persisted status is IN_TRANSIT.
	 *
	 * @throws Exception if a mock HTTP request fails
	 */
	@Test
	void allowsValidIntermediateStatusTransitions() throws Exception {
		String key = newKey();
		String trackingId = createDelivery(key, "Address test");

		changeStatus(trackingId, "ASSIGNED");
		changeStatus(trackingId, "PICKED_UP");
		changeStatus(trackingId, "IN_TRANSIT");

		assertEquals(
				DeliveryStatus.IN_TRANSIT,
				deliveryRepository.findByTrackingId(trackingId).orElseThrow().getStatus()
		);
	}

	/**
	 * Sends the same creation request twice with the same idempotency key
	 * and verifies that the replay returns the original tracking ID.
	 *
	 * @throws Exception if a mock HTTP request fails
	 */
	@Test
	void sameIdempotencyKeyAndPayloadReturnsSameDelivery() throws Exception {
		String key = newKey();
		String requestBody = requestBody(key, "Address test");

		mockMvc.perform(
						post(API)
								.with(httpBasic(USERNAME, PASSWORD))
								.contentType(MediaType.APPLICATION_JSON)
								.content(requestBody))
				.andExpect(status().isCreated());

		String originalTrackingId = deliveryRepository
				.findByIdempotencyKey(key).orElseThrow().getTrackingId();

		MvcResult replay = mockMvc.perform(
						post(API)
								.with(httpBasic(USERNAME, PASSWORD))
								.contentType(MediaType.APPLICATION_JSON)
								.content(requestBody))
				.andExpect(status().isCreated())
				.andReturn();

		assertTrue(replay.getResponse().getContentAsString().contains(originalTrackingId));
	}

	/**
	 * Creates a delivery, then reuses its idempotency key with a different
	 * delivery address and verifies that the API returns 409 Conflict.
	 *
	 * @throws Exception if a mock HTTP request fails
	 */
	@Test
	void sameIdempotencyKeyWithDifferentPayloadReturnsConflict() throws Exception {
		String key = newKey();
		createDelivery(key, "Original address");

		mockMvc.perform(
						post(API)
								.with(httpBasic(USERNAME, PASSWORD))
								.contentType(MediaType.APPLICATION_JSON)
								.content(requestBody(key, "Different address")))
				.andExpect(status().isConflict());
	}

	/**
	 * Creates a delivery through the API and reads its persisted tracking ID
	 * from the repository.
	 *
	 * @param key idempotency key to use for the request
	 * @param address delivery address to include in the request
	 * @return the tracking ID assigned to the newly created delivery
	 * @throws Exception if the mock HTTP request fails
	 */
	private String createDelivery(String key, String address) throws Exception {
		mockMvc.perform(
						post(API)
								.with(httpBasic(USERNAME, PASSWORD))
								.contentType(MediaType.APPLICATION_JSON)
								.content(requestBody(key, address)))
				.andExpect(status().isCreated());

		return deliveryRepository.findByIdempotencyKey(key)
				.orElseThrow()
				.getTrackingId();
	}

	/**
	 * Sends a PATCH request to move a delivery to the specified target status.
	 *
	 * @param trackingId ID of the delivery to update
	 * @param status target status name, such as ASSIGNED
	 * @throws Exception if the mock HTTP request fails
	 */
	private void changeStatus(String trackingId, String status) throws Exception {
		mockMvc.perform(
						patch(API + "/" + trackingId + "/status")
								.with(httpBasic(USERNAME, PASSWORD))
								.contentType(MediaType.APPLICATION_JSON)
								// Enum request bodies are JSON strings, so the value needs quotes.
								.content("\"" + status + "\""))
				.andExpect(status().isOk());
	}

	/**
	 * Builds a valid JSON request body for creating a delivery.
	 *
	 * @param key idempotency key to include in the request
	 * @param address delivery address to include in the request
	 * @return JSON request body
	 */
	private String requestBody(String key, String address) {
		return """
                {
                  "orderId": 123,
                  "pickupAddress": "Restaurant test2",
                  "deliveryAddress": "%s",
                  "customerPhone": "+306900000000",
                  "callbackUrl": "http://localhost:8080/api/callback",
                  "idempotencyKey": "%s"
                }
                """.formatted(address, key);
	}

	/**
	 * Generates a unique idempotency key so that separate tests do not reuse
	 * delivery records.
	 *
	 * @return a unique test key
	 */
	private String newKey() {return "test-" + UUID.randomUUID();}
}