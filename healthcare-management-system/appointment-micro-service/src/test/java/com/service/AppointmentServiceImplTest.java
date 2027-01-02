package com.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalTime;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.RestTemplate;

import com.bean.Doctor;
import com.bean.Patient;
import com.entity.Appointment;
import com.entity.Slot;
import com.exception.ResourceNotFoundException;
import com.repository.AppointmentRepository;
import com.repository.SlotRepository;

/** Covers the billing message sent on booking. The repositories, remote calls and Kafka are mocked. */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

	@Mock
	private AppointmentRepository appointmentRepository;

	@Mock
	private SlotRepository slotRepository;

	@Mock
	private RestTemplate restTemplate;

	@Mock
	private AppointmentRemoteClient remoteClient;

	@Mock
	private KafkaTemplate<String, Appointment> kafkaTemplate;

	@InjectMocks
	private AppointmentServiceImpl appointmentService;

	@Nested
	@DisplayName("createAppointment billing message")
	class CreateAppointmentBillingMessage {

		private Appointment appointment;
		private Slot slot;

		@BeforeEach
		void setUp() throws Exception {
			appointment = new Appointment();
			appointment.setPid("1");
			appointment.setDid("7");
			appointment.setTimeslot("10:00");

			Doctor doctor = new Doctor();
			doctor.setDid(7);
			doctor.setSlotAvailibility(new String[] { "10:00", "11:00" });

			slot = new Slot();
			slot.setSid(3);

			when(remoteClient.fetchPatient(appointment)).thenReturn(new Patient());
			when(remoteClient.fetchDoctor(7)).thenReturn(doctor);
			when(slotRepository.getSlotByDocIdAndTime(LocalTime.of(10, 0), 7)).thenReturn(slot);
		}

		@Test
		void usesTheGeneratedAppointmentIdAsKey() throws Exception {
			// The database assigns the id on save, so the key must be read after that.
			when(appointmentRepository.save(appointment)).thenAnswer(call -> {
				appointment.setAid(42);
				return appointment;
			});
			when(remoteClient.updateDoctorSlots(any())).thenReturn("Slot has been added successfully");
			when(kafkaTemplate.send("billing-topic", "42", appointment)).thenReturn(new CompletableFuture<>());

			assertEquals("Appointment Created Successfully", appointmentService.createAppointment(appointment));

			verify(kafkaTemplate).send("billing-topic", "42", appointment);
		}

		@Test
		void sendsNothingWhenTheSlotIsTaken() {
			slot.setBookFlag(true);

			assertThrows(ResourceNotFoundException.class, () -> appointmentService.createAppointment(appointment));

			verifyNoInteractions(kafkaTemplate);
		}

	}

}
