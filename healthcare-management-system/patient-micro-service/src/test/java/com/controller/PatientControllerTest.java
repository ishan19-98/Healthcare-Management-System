package com.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bean.PatientDTO;
import com.exception.ConflictException;
import com.exception.GlobalException;
import com.exception.ResourceNotFoundException;
import com.service.PatientService;

/**
 * Tests the web layer only: routing, validation, JSON and error responses.
 * PatientService is mocked, so no Spring context or database is started.
 */
@ExtendWith(MockitoExtension.class)
class PatientControllerTest {

	private static final String VALID_PATIENT = """
			{"pid": 1, "pname": "Asha Verma", "age": 34, "phoneno": 9876543210}
			""";

	@Mock
	private PatientService patientService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new PatientController(patientService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Nested
	@DisplayName("POST /patients")
	class StorePatient {

		@Test
		void storesPatientAndReturnsServiceMessage() throws Exception {
			when(patientService.storePatient(any())).thenReturn("Patient Asha Verma details stored successfully");

			mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_PATIENT))
					.andExpect(status().isOk())
					.andExpect(content().string("Patient Asha Verma details stored successfully"));

			ArgumentCaptor<PatientDTO> sent = ArgumentCaptor.forClass(PatientDTO.class);
			verify(patientService).storePatient(sent.capture());
			assertPatient(sent.getValue(), 1, "Asha Verma", 34, 9876543210L);
		}

		@ParameterizedTest(name = "{0}")
		@CsvSource(delimiter = '|', textBlock = """
				missing id    | {"pname": "Asha", "age": 34, "phoneno": 9876543210}            | pid
				zero id       | {"pid": 0, "pname": "Asha", "age": 34, "phoneno": 9876543210}  | Id should be positive
				missing name  | {"pid": 1, "age": 34, "phoneno": 9876543210}                   | Name is a mandatory field.
				blank name    | {"pid": 1, "pname": "  ", "age": 34, "phoneno": 9876543210}    | Name is a mandatory field.
				negative age  | {"pid": 1, "pname": "Asha", "age": -1, "phoneno": 9876543210}  | Age should be greater than 0
				missing age   | {"pid": 1, "pname": "Asha", "phoneno": 9876543210}             | Age is a mandatory field.
				missing phone | {"pid": 1, "pname": "Asha", "age": 34}                | Phone number is a mandatory field.
				age over 120  | {"pid": 1, "pname": "Asha", "age": 121, "phoneno": 9876543210} | Age should not be more than 120
				negative phone | {"pid": 1, "pname": "Asha", "age": 34, "phoneno": -5}          | Phone number should have 10 digits
				9 digit phone | {"pid": 1, "pname": "Asha", "age": 34, "phoneno": 999999999}   | Phone number should have 10 digits
				11 digit phone | {"pid": 1, "pname": "Asha", "age": 34, "phoneno": 10000000000} | Phone number should have 10 digits
				""")
		void rejectsInvalidPatient(String scenario, String body, String expectedMessage) throws Exception {
			mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message", containsString(expectedMessage)));

			verifyNoInteractions(patientService);
		}

		@ParameterizedTest(name = "age {0}, phone {1}")
		@CsvSource({ "1, 1000000000", "120, 9999999999" })
		void acceptsSmallestAndLargestAllowedValues(int age, long phoneno) throws Exception {
			mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON)
					.content("{\"pid\": 1, \"pname\": \"Asha\", \"age\": %d, \"phoneno\": %d}".formatted(age, phoneno)))
					.andExpect(status().isOk());

			verify(patientService).storePatient(any());
		}

		@Test
		void returnsConflictWhenIdAlreadyExists() throws Exception {
			when(patientService.storePatient(any())).thenThrow(new ConflictException("Patient already exists"));

			mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_PATIENT))
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.message").value("Patient already exists"));
		}

		@Test
		void returnsServerErrorWhenServiceFails() throws Exception {
			when(patientService.storePatient(any())).thenThrow(new GlobalException("Could not store patient"));

			mockMvc.perform(post("/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_PATIENT))
					.andExpect(status().isInternalServerError())
					.andExpect(jsonPath("$.message").value("Could not store patient"));
		}

		@Test
		void rejectsBodyThatIsNotJson() throws Exception {
			mockMvc.perform(post("/patients").contentType(MediaType.TEXT_PLAIN).content("Asha"))
					.andExpect(status().isUnsupportedMediaType());

			verifyNoInteractions(patientService);
		}
	}

	@Nested
	@DisplayName("GET /patients/{id}")
	class FindPatient {

		@Test
		void returnsPatient() throws Exception {
			when(patientService.findPatientById(1)).thenReturn(patient(1, "Asha Verma", 34, 9876543210L));

			mockMvc.perform(get("/patients/1"))
					.andExpect(status().isOk())
					.andExpect(content().contentType(MediaType.APPLICATION_JSON))
					.andExpect(content().json(VALID_PATIENT, true));
		}

		@Test
		void returnsNotFoundWhenPatientDoesNotExist() throws Exception {
			when(patientService.findPatientById(99)).thenThrow(new ResourceNotFoundException("Patient doesn't exist"));

			mockMvc.perform(get("/patients/99"))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.message").value("Patient doesn't exist"));
		}

		@ParameterizedTest
		@ValueSource(strings = { "0", "-1", "abc" })
		void rejectsInvalidId(String id) throws Exception {
			mockMvc.perform(get("/patients/{id}", id)).andExpect(status().isBadRequest());

			verifyNoInteractions(patientService);
		}
	}

	@Nested
	@DisplayName("PUT /patients")
	class UpdatePatientDetails {

		@Test
		void passesOnlyProvidedFieldsToService() throws Exception {
			when(patientService.updatePatientDetails(any())).thenReturn("Patient Asha Rao details updated successfully");

			mockMvc.perform(put("/patients").contentType(MediaType.APPLICATION_JSON)
					.content("{\"pid\": 1, \"pname\": \"Asha Rao\"}"))
					.andExpect(status().isOk())
					.andExpect(content().string("Patient Asha Rao details updated successfully"));

			ArgumentCaptor<PatientDTO> sent = ArgumentCaptor.forClass(PatientDTO.class);
			verify(patientService).updatePatientDetails(sent.capture());
			assertPatient(sent.getValue(), 1, "Asha Rao", null, null);
		}

		@ParameterizedTest(name = "{0}")
		@CsvSource(delimiter = '|', textBlock = """
				only id       | {"pid": 1}
				only age      | {"pid": 1, "age": 35}
				only phone    | {"pid": 1, "phoneno": 9123456780}
				""")
		void acceptsUpdateWithoutName(String scenario, String body) throws Exception {
			mockMvc.perform(put("/patients").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isOk());

			verify(patientService).updatePatientDetails(any());
		}

		@ParameterizedTest(name = "{0}")
		@CsvSource(delimiter = '|', textBlock = """
				missing id    | {"pname": "Asha"}             | pid
				zero id       | {"pid": 0, "pname": "Asha"}   | Id should be positive
				empty name    | {"pid": 1, "pname": ""}       | Name should not be blank.
				blank name    | {"pid": 1, "pname": "  "}     | Name should not be blank.
				zero age      | {"pid": 1, "age": 0}          | Age should be greater than 0
				negative age  | {"pid": 1, "age": -7}         | Age should be greater than 0
				age over 120  | {"pid": 1, "age": 121}        | Age should not be more than 120
				short phone   | {"pid": 1, "phoneno": 12345}  | Phone number should have 10 digits
				long phone    | {"pid": 1, "phoneno": 10000000000} | Phone number should have 10 digits
				""")
		void rejectsInvalidUpdate(String scenario, String body, String expectedMessage) throws Exception {
			mockMvc.perform(put("/patients").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message", containsString(expectedMessage)));

			verifyNoInteractions(patientService);
		}

		@Test
		void returnsNotFoundWhenPatientDoesNotExist() throws Exception {
			when(patientService.updatePatientDetails(any()))
					.thenThrow(new ResourceNotFoundException("Patient doesn't exist"));

			mockMvc.perform(put("/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_PATIENT))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.message").value("Patient doesn't exist"));
		}
	}

	@Nested
	@DisplayName("GET /patients")
	class FindAllPatients {

		@Test
		void usesDefaultPagingAndReturnsPage() throws Exception {
			Pageable defaults = PageRequest.of(0, 5, Sort.by("pid").ascending());
			when(patientService.findAllPatients(defaults))
					.thenReturn(new PageImpl<>(List.of(patient(1, "Asha Verma", 34, 9876543210L)), defaults, 1));

			mockMvc.perform(get("/patients"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.content.length()").value(1))
					.andExpect(jsonPath("$.content[0].pname").value("Asha Verma"))
					.andExpect(jsonPath("$.totalElements").value(1));
		}

		@ParameterizedTest(name = "direction={0} sorts {1}")
		@CsvSource({ "desc, DESC", "DESC, DESC", "asc, ASC", "unknown, ASC" })
		void appliesRequestedPagingAndSorting(String direction, Sort.Direction expected) throws Exception {
			Pageable requested = PageRequest.of(2, 10, Sort.by(expected, "pname"));
			when(patientService.findAllPatients(requested)).thenReturn(new PageImpl<>(List.of(), requested, 0));

			mockMvc.perform(get("/patients").param("page", "2").param("size", "10")
					.param("sortBy", "pname").param("direction", direction))
					.andExpect(status().isOk());

			verify(patientService).findAllPatients(requested);
		}
	}

	@Nested
	@DisplayName("GET /patients/phone/{phoneno}")
	class FindPatientsByPhoneNo {

		@Test
		void returnsEveryPatientWithNumber() throws Exception {
			when(patientService.findPatientsByPhoneNumber(9876543210L)).thenReturn(List.of(
					patient(1, "Asha Verma", 34, 9876543210L), patient(2, "Ravi Verma", 8, 9876543210L)));

			mockMvc.perform(get("/patients/phone/9876543210"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.length()").value(2))
					.andExpect(jsonPath("$[0].pname").value("Asha Verma"))
					.andExpect(jsonPath("$[1].pname").value("Ravi Verma"));
		}

		@Test
		void returnsEmptyListWhenNoPatientHasNumber() throws Exception {
			when(patientService.findPatientsByPhoneNumber(1L)).thenReturn(List.of());

			mockMvc.perform(get("/patients/phone/1"))
					.andExpect(status().isOk())
					.andExpect(content().json("[]", true));
		}
	}

	@Nested
	@DisplayName("GET /patients/predict-attendance")
	class PredictPatientAvailability {

		@Test
		void passesParametersInOrderAndReturnsPrediction() throws Exception {
			when(patientService.predictPatientAvailability(5, 10, 2))
					.thenReturn("Patient is likely to attend the appointment");

			mockMvc.perform(get("/patients/predict-attendance").param("distanceFromClinicKm", "5")
					.param("previousNumberOfAppointments", "10").param("pastNoShowCount", "2"))
					.andExpect(status().isOk())
					.andExpect(content().string("Patient is likely to attend the appointment"));
		}

		@Test
		void rejectsMissingDistance() throws Exception {
			mockMvc.perform(get("/patients/predict-attendance")
					.param("previousNumberOfAppointments", "10").param("pastNoShowCount", "2"))
					.andExpect(status().isBadRequest());

			verifyNoInteractions(patientService);
		}
	}

	private static PatientDTO patient(Integer pid, String pname, Integer age, Long phoneno) {
		PatientDTO patient = new PatientDTO();
		patient.setPid(pid);
		patient.setPname(pname);
		patient.setAge(age);
		patient.setPhoneno(phoneno);
		return patient;
	}

	private static void assertPatient(PatientDTO actual, Integer pid, String pname, Integer age, Long phoneno) {
		assertEquals(pid, actual.getPid());
		assertEquals(pname, actual.getPname());
		assertEquals(age, actual.getAge());
		assertEquals(phoneno, actual.getPhoneno());
	}
}
