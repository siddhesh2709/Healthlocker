package com.healthlocker;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

	@Autowired
	private MockMvc mockMvc;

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
	void profileEndpointsRejectAnonymousRequests() throws Exception {
		mockMvc.perform(get("/api/v1/account/me")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/patients/me")).andExpect(status().isForbidden());
	}
}
