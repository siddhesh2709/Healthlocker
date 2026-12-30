package com.healthlocker;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:healthlocker-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class HealthLockerApplicationTests {
	private static final Path STORAGE_DIRECTORY = Path.of(
			System.getProperty("java.io.tmpdir"), "healthlocker-test-" + UUID.randomUUID());

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void storageProperties(DynamicPropertyRegistry registry) {
		registry.add("healthlocker.storage.local-directory", STORAGE_DIRECTORY::toString);
	}

	@AfterAll
	static void cleanStorage() throws IOException {
		if (!Files.exists(STORAGE_DIRECTORY)) return;
		try (var paths = Files.walk(STORAGE_DIRECTORY)) {
			for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
				Files.deleteIfExists(path);
			}
		}
	}

	@Test
	void contextLoads() {
	}

	@Test
	void patientCanReadAndUpdateTheirProfile() throws Exception {
		String email = "profile-" + UUID.randomUUID() + "@healthlocker.test";
		MvcResult registration = mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"Secure123!","fullName":"Profile Patient","role":"PATIENT"}
								""".formatted(email)))
				.andExpect(status().isOk())
				.andReturn();
		String token = com.jayway.jsonpath.JsonPath.read(
				registration.getResponse().getContentAsString(), "$.accessToken");

		mockMvc.perform(get("/api/v1/account/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email", is(email)))
				.andExpect(jsonPath("$.fullName", is("Profile Patient")));

		mockMvc.perform(put("/api/v1/account/me")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"fullName":"Updated Patient"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName", is("Updated Patient")));

		mockMvc.perform(put("/api/v1/patients/me")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"bloodGroup":"O+","emergencyContactName":"Trusted Contact","emergencyContactPhone":"+911234567890"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bloodGroup", is("O+")))
				.andExpect(jsonPath("$.emergencyContactName", is("Trusted Contact")));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"Secure123!"}
								""".formatted(email)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email", is(email)))
				.andExpect(jsonPath("$.role", is("PATIENT")));
	}

	@Test
	void publicRegistrationCannotAssignAProviderRole() throws Exception {
		String email = "unverified-doctor-" + UUID.randomUUID() + "@healthlocker.test";

		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"Secure123!","fullName":"Unverified Doctor","role":"DOCTOR"}
								""".formatted(email)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role", is("PATIENT")));
	}

	@Test
	void patientRecordsAreOwnerOnlyAndDoNotExposePersistenceEntities() throws Exception {
		String firstToken = registerPatient("records-owner-" + UUID.randomUUID() + "@healthlocker.test");
		String secondToken = registerPatient("records-other-" + UUID.randomUUID() + "@healthlocker.test");
		byte[] pngSignature = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
		MockMultipartFile file = new MockMultipartFile("file", "../synthetic-lab.png", "image/png", pngSignature);
		MvcResult createdRecord = mockMvc.perform(multipart("/api/v1/records")
						.file(file)
						.param("title", "Synthetic lab report")
						.param("category", "LABORATORY")
						.header("Authorization", "Bearer " + firstToken)
				)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.storageKey").doesNotExist())
				.andExpect(jsonPath("$.createdBy").doesNotExist())
				.andExpect(jsonPath("$.patient").doesNotExist())
				.andExpect(jsonPath("$.fileName", is("synthetic-lab.png")))
				.andExpect(jsonPath("$.verificationState", is("PATIENT_UPLOADED")))
				.andReturn();
		String recordId = com.jayway.jsonpath.JsonPath.read(
				createdRecord.getResponse().getContentAsString(), "$.id");

		mockMvc.perform(get("/api/v1/records/" + recordId)
						.header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/records/" + recordId)
						.header("Authorization", "Bearer " + secondToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/records/" + recordId + "/content")
						.header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk())
				.andExpect(result -> org.junit.jupiter.api.Assertions.assertArrayEquals(
						pngSignature, result.getResponse().getContentAsByteArray()));

		mockMvc.perform(get("/api/v1/records")
						.param("q", "synthetic")
						.param("category", "LABORATORY")
						.header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].title", is("Synthetic lab report")));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.delete("/api/v1/records/" + recordId)
						.header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isNoContent());
	}

	@Test
	void patientUploadRejectsContentThatDoesNotMatchItsExtension() throws Exception {
		String token = registerPatient("invalid-file-" + UUID.randomUUID() + "@healthlocker.test");
		MockMultipartFile file = new MockMultipartFile(
				"file", "not-a-pdf.pdf", "application/pdf", "not a PDF".getBytes(java.nio.charset.StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/api/v1/records")
						.file(file)
						.param("title", "Invalid synthetic report")
						.param("category", "LABORATORY")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
	}

	@Test
	void profileEndpointsRejectAnonymousRequests() throws Exception {
		mockMvc.perform(get("/api/v1/account/me")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/patients/me")).andExpect(status().isForbidden());
	}

	private String registerPatient(String email) throws Exception {
		MvcResult registration = mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"Secure123!","fullName":"Test Patient"}
								""".formatted(email)))
				.andExpect(status().isOk())
				.andReturn();
		return com.jayway.jsonpath.JsonPath.read(
				registration.getResponse().getContentAsString(), "$.accessToken");
	}
}
