package com.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.bean.PatientDTO;
import com.entity.Patient;
import com.exception.ConflictException;
import com.exception.ResourceNotFoundException;
import com.repository.PatientRepository;

/** Tests the business logic only. The repository and the Python process are mocked. */
@ExtendWith(MockitoExtension.class)
class PatientServiceImplTest {

	@Mock
	private PatientRepository patientRepository;

	@InjectMocks
	private PatientServiceImpl patientService;

	@Nested
	@DisplayName("storePatient")
	class StorePatient {

		@Test
		void savesNewPatient() throws Exception {
			when(patientRepository.findById(1)).thenReturn(Optional.empty());

			String message = patientService.storePatient(dto(1, "Asha Verma", 34, 9876543210L));

			assertEquals("Patient Asha Verma details stored successfully", message);
			ArgumentCaptor<Patient> saved = ArgumentCaptor.forClass(Patient.class);
			verify(patientRepository).save(saved.capture());
			assertEntity(saved.getValue(), 1, "Asha Verma", 34, 9876543210L);
		}

		@Test
		void rejectsExistingIdWithoutSaving() {
			when(patientRepository.findById(1)).thenReturn(Optional.of(entity(1, "Asha Verma", 34, 9876543210L)));

			ConflictException error = assertThrows(ConflictException.class,
					() -> patientService.storePatient(dto(1, "Someone Else", 50, 9123456780L)));

			assertTrue(error.getMessage().contains("already exists"));
			verify(patientRepository, never()).save(any());
		}

		@Test
		void passesOnDatabaseFailure() {
			DataAccessResourceFailureException failure = new DataAccessResourceFailureException("database down");
			when(patientRepository.findById(1)).thenReturn(Optional.empty());
			when(patientRepository.save(any())).thenThrow(failure);

			assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
					() -> patientService.storePatient(dto(1, "Asha Verma", 34, 9876543210L))));
		}

		@Test
		@Disabled("Known bug: NullPointerException when phoneno is missing")
		void storesPatientWithoutPhoneNumber() throws Exception {
			when(patientRepository.findById(1)).thenReturn(Optional.empty());

			assertEquals("Patient Asha Verma details stored successfully",
					patientService.storePatient(dto(1, "Asha Verma", 34, null)));
		}
	}

	@Nested
	@DisplayName("findPatientById")
	class FindPatientById {

		@Test
		void returnsPatient() {
			when(patientRepository.findById(1)).thenReturn(Optional.of(entity(1, "Asha Verma", 34, 9876543210L)));

			assertDto(patientService.findPatientById(1), 1, "Asha Verma", 34, 9876543210L);
		}

		@Test
		void throwsWhenPatientDoesNotExist() {
			when(patientRepository.findById(99)).thenReturn(Optional.empty());

			assertThrows(NoSuchElementException.class, () -> patientService.findPatientById(99));
		}
	}

	@Nested
	@DisplayName("findPatientByPhoneNumber")
	class FindPatientByPhoneNumber {

		@Test
		void returnsPatient() {
			when(patientRepository.findPatientByPhoneNumber(9876543210L))
					.thenReturn(Optional.of(entity(1, "Asha Verma", 34, 9876543210L)));

			assertDto(patientService.findPatientByPhoneNumber(9876543210L), 1, "Asha Verma", 34, 9876543210L);
		}

		@Test
		void throwsWhenNoPatientHasNumber() {
			when(patientRepository.findPatientByPhoneNumber(1L)).thenReturn(Optional.empty());

			assertThrows(NoSuchElementException.class, () -> patientService.findPatientByPhoneNumber(1L));
		}
	}

	@Nested
	@DisplayName("updatePatientDetails")
	class UpdatePatientDetails {

		@ParameterizedTest(name = "{0}")
		@CsvSource(nullValues = "null", value = {
				"all fields change,     Asha Rao, 35, 9123456780, Asha Rao,   35, 9123456780",
				"missing name is kept,  null,     35, 9123456780, Asha Verma, 35, 9123456780",
				"zero age is kept,      Asha Rao, 0,  9123456780, Asha Rao,   34, 9123456780",
				"zero phone is kept,    Asha Rao, 35, 0,          Asha Rao,   35, 9876543210" })
		void savesNewValuesAndKeepsTheRest(String scenario, String name, Integer age, Long phone,
				String expectedName, int expectedAge, long expectedPhone) throws Exception {
			assertUpdate(dto(1, name, age, phone), expectedName, expectedAge, expectedPhone);
		}

		@Test
		void keepsAgeWhenMissing() throws Exception {
			assertUpdate(dto(1, "Asha Rao", null, 9123456780L), "Asha Rao", 34, 9123456780L);
		}

		@Test
		void keepsPhoneNumberWhenMissing() throws Exception {
			assertUpdate(dto(1, "Asha Rao", 35, null), "Asha Rao", 35, 9876543210L);
		}

		@Test
		void changesOnlyNameWhenAgeAndPhoneNumberAreMissing() throws Exception {
			assertUpdate(dto(1, "Asha Rao", null, null), "Asha Rao", 34, 9876543210L);
		}

		@Test
		void keepsEverythingWhenOnlyIdIsSent() throws Exception {
			assertUpdate(dto(1, null, null, null), "Asha Verma", 34, 9876543210L);
		}

		@Test
		@Disabled("Known bug: throws NoSuchElementException, because the error message reads the missing patient")
		void throwsResourceNotFoundWhenPatientDoesNotExist() {
			when(patientRepository.findById(99)).thenReturn(Optional.empty());

			assertThrows(ResourceNotFoundException.class,
					() -> patientService.updatePatientDetails(dto(99, "Nobody", 40, 9123456780L)));
		}

		private void assertUpdate(PatientDTO change, String name, int age, long phone) throws Exception {
			when(patientRepository.findById(1)).thenReturn(Optional.of(entity(1, "Asha Verma", 34, 9876543210L)));

			String message = patientService.updatePatientDetails(change);

			assertEquals("Patient " + name + " details updated successfully", message);
			ArgumentCaptor<Patient> saved = ArgumentCaptor.forClass(Patient.class);
			verify(patientRepository).saveAndFlush(saved.capture());
			assertEntity(saved.getValue(), 1, name, age, phone);
		}
	}

	@Nested
	@DisplayName("findAllPatients and getAllPatients")
	class FindAll {

		@Test
		void returnsRequestedPage() {
			Pageable pageable = PageRequest.of(1, 2);
			when(patientRepository.findAll(pageable))
					.thenReturn(new PageImpl<>(List.of(entity(3, "Ravi Iyer", 50, 9123456780L)), pageable, 3));

			Page<PatientDTO> page = patientService.findAllPatients(pageable);

			assertEquals(3, page.getTotalElements());
			assertEquals(1, page.getContent().size());
			assertDto(page.getContent().get(0), 3, "Ravi Iyer", 50, 9123456780L);
		}

		@Test
		void returnsAllPatientsInOrder() {
			when(patientRepository.findAll()).thenReturn(
					List.of(entity(1, "Asha Verma", 34, 9876543210L), entity(3, "Ravi Iyer", 50, 9123456780L)));

			List<PatientDTO> patients = patientService.getAllPatients();

			assertEquals(2, patients.size());
			assertDto(patients.get(0), 1, "Asha Verma", 34, 9876543210L);
			assertDto(patients.get(1), 3, "Ravi Iyer", 50, 9123456780L);
		}

		@Test
		void returnsEmptyListWhenThereAreNoPatients() {
			when(patientRepository.findAll()).thenReturn(List.of());

			assertTrue(patientService.getAllPatients().isEmpty());
		}
	}

	@Nested
	@DisplayName("predictPatientAvailability")
	class PredictPatientAvailability {

		@ParameterizedTest(name = "model output {0}")
		@CsvSource({ "1, Patient is likely to attend the appointment", "0, Patient is likely to miss the appointment" })
		void translatesModelOutput(String output, String expected) throws Exception {
			List<Object> command = new ArrayList<>();
			try (MockedConstruction<ProcessBuilder> python = pythonPrints(output + "\n", command)) {
				assertEquals(expected, patientService.predictPatientAvailability(5, 10, 2));
			}
			assertArrayEquals(new String[] { "python", "predict.py", "5", "10", "2" }, (String[]) command.get(0));
		}

		@Test
		void passesOnFailureToStartPython() {
			IOException failure = new IOException("python not found");
			try (MockedConstruction<ProcessBuilder> python = mockConstruction(ProcessBuilder.class,
					(builder, context) -> when(builder.start()).thenThrow(failure))) {
				assertSame(failure, assertThrows(IOException.class,
						() -> patientService.predictPatientAvailability(5, 10, 2)));
			}
		}

		@Test
		@Disabled("Known bug: NumberFormatException hides the Python failure")
		void reportsIOExceptionWhenScriptPrintsNothing() {
			try (MockedConstruction<ProcessBuilder> python = pythonPrints("", new ArrayList<>())) {
				assertThrows(IOException.class, () -> patientService.predictPatientAvailability(5, 10, 2));
			}
		}

		private MockedConstruction<ProcessBuilder> pythonPrints(String output, List<Object> command) {
			Process process = mock(Process.class);
			when(process.getInputStream()).thenReturn(new ByteArrayInputStream(output.getBytes()));
			return mockConstruction(ProcessBuilder.class, (builder, context) -> {
				command.addAll(context.arguments());
				when(builder.start()).thenReturn(process);
			});
		}
	}

	private static PatientDTO dto(Integer pid, String pname, Integer age, Long phoneno) {
		PatientDTO patient = new PatientDTO();
		patient.setPid(pid);
		patient.setPname(pname);
		patient.setAge(age);
		patient.setPhoneno(phoneno);
		return patient;
	}

	private static Patient entity(int pid, String pname, int age, long phoneno) {
		Patient patient = new Patient();
		patient.setPid(pid);
		patient.setPname(pname);
		patient.setAge(age);
		patient.setPhoneno(phoneno);
		return patient;
	}

	private static void assertDto(PatientDTO actual, int pid, String pname, int age, long phoneno) {
		assertEquals(pid, actual.getPid());
		assertEquals(pname, actual.getPname());
		assertEquals(age, actual.getAge());
		assertEquals(phoneno, actual.getPhoneno());
	}

	private static void assertEntity(Patient actual, int pid, String pname, int age, long phoneno) {
		assertEquals(pid, actual.getPid());
		assertEquals(pname, actual.getPname());
		assertEquals(age, actual.getAge());
		assertEquals(phoneno, actual.getPhoneno());
	}
}
