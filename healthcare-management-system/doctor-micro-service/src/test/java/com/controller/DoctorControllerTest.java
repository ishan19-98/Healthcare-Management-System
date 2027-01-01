package com.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.service.DoctorService;

/** Tests the phone number rule in the web layer. DoctorService is mocked, so no Spring context is started. */
@ExtendWith(MockitoExtension.class)
class DoctorControllerTest {

	@Mock
	private DoctorService doctorService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new DoctorController(doctorService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Nested
	@DisplayName("POST /doctors")
	class StoreDoctor {

		@ParameterizedTest
		@ValueSource(longs = { 1000000000L, 9999999999L })
		void acceptsTenDigitPhoneNumber(long phoneno) throws Exception {
			mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content(doctor(phoneno)))
					.andExpect(status().isOk());

			verify(doctorService).storeDoctor(any());
		}

		@ParameterizedTest
		@ValueSource(longs = { -5, 0, 999999999L, 10000000000L })
		void rejectsOtherPhoneNumbers(long phoneno) throws Exception {
			mockMvc.perform(post("/doctors").contentType(MediaType.APPLICATION_JSON).content(doctor(phoneno)))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message", containsString("Phone number should have 10 digits")));

			verifyNoInteractions(doctorService);
		}

		private String doctor(long phoneno) {
			return "{\"did\": 1, \"dname\": \"Dr. Rao\", \"age\": 45, \"phoneno\": %d}".formatted(phoneno);
		}
	}

	@Nested
	@DisplayName("PUT /doctors")
	class UpdateDoctorDetails {

		@ParameterizedTest
		@ValueSource(longs = { -5, 999999999L, 10000000000L })
		void rejectsInvalidPhoneNumber(long phoneno) throws Exception {
			mockMvc.perform(put("/doctors").contentType(MediaType.APPLICATION_JSON)
					.content("{\"did\": 1, \"phoneno\": %d}".formatted(phoneno)))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message", containsString("Phone number should have 10 digits")));

			verifyNoInteractions(doctorService);
		}

		@Test
		void acceptsUpdateWithoutPhoneNumber() throws Exception {
			mockMvc.perform(put("/doctors").contentType(MediaType.APPLICATION_JSON)
					.content("{\"did\": 1, \"dname\": \"Dr. Rao\"}"))
					.andExpect(status().isOk());

			verify(doctorService).updateDoctorDetails(any());
		}
	}

	@Test
	@DisplayName("POST /doctors/slot ignores the phone number, because the appointment service sends its own copy")
	void slotUpdateDoesNotCheckPhoneNumber() throws Exception {
		when(doctorService.addSlotDetails(any())).thenReturn(1);

		mockMvc.perform(post("/doctors/slot").contentType(MediaType.APPLICATION_JSON)
				.content("{\"did\": 1, \"phoneno\": 0, \"slotAvailibility\": [\"10:00\"]}"))
				.andExpect(status().isOk());
	}
}
