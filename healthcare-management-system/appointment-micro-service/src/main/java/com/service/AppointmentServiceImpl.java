package com.service;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.bean.Doctor;
import com.bean.Patient;
import com.config.KafkaTopicConfig;
import com.entity.Appointment;
import com.entity.Slot;
import com.exception.ResourceNotFoundException;
import com.exception.GlobalException;
import com.repository.AppointmentRepository;
import com.repository.SlotRepository;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Service
public class 	AppointmentServiceImpl implements AppointmentService {

	private AppointmentRepository appointmentRepository;
	
	private SlotRepository slotRepository;
	
	private RestTemplate restTemplate;
	
    private AppointmentRemoteClient remoteClient;
    
    private KafkaTemplate<String, Appointment> kafkaTemplate;
	
	public AppointmentServiceImpl(AppointmentRepository appointmentRepository,SlotRepository slotRepository,
			RestTemplate restTemplate,AppointmentRemoteClient remoteClient, KafkaTemplate<String, Appointment> kafkaTemplate )
	{
		this.appointmentRepository=appointmentRepository;
		this.slotRepository=slotRepository;
		this.restTemplate=restTemplate;
		this.remoteClient=remoteClient;
		this.kafkaTemplate=kafkaTemplate;
	}
	
	@Override
	@Transactional(rollbackFor = Exception.class)
	public String createAppointment(Appointment appointment) throws GlobalException, ResourceNotFoundException {
		Patient patient = remoteClient.fetchPatient(appointment);
		if(patient != null)
		{
			Doctor doctor = remoteClient.fetchDoctor(Integer.parseInt(appointment.getDid()));
            if(doctor != null)
            {
            	String timeslot = appointment.getTimeslot();
            	Slot slot = slotRepository.getSlotByDocIdAndTime(LocalTime.parse(timeslot),Integer.parseInt(appointment.getDid()) );
            	if(slot==null)
            	{
        			throw new ResourceNotFoundException("There is no available slot exists for given time. Try booking some other time slot.");
            	}
            	if(!slot.isBookFlag())
            	{
            		appointment.setPatientName(patient.getPname());
            		appointment.setDoctorName(doctor.getDname());
            		appointmentRepository.save(appointment);
            		slotRepository.updateSlotDetails(true, slot.getSid(),doctor.getDid());
            		String[] timeAry = doctor.getSlotAvailibility();
            		Set<String> timeLst = new LinkedHashSet<>(Arrays.asList(timeAry)); 
            		timeLst.remove(timeslot);
            		List<String> timeLstUpdated=timeLst.stream().sorted().collect(Collectors.toList());
            		String[] array = timeLstUpdated.toArray(new String[0]);
            		doctor.setSlotAvailibility(array);
            		String docUpdated = remoteClient.updateDoctorSlots(doctor);
            		if(docUpdated.equalsIgnoreCase("Slot has been added successfully"))
            		{
            			kafkaTemplate.send(KafkaTopicConfig.BILLING_TOPIC, String.valueOf(appointment.getAid()), appointment)
            			.whenComplete((result,ex) -> {
            			if(ex!=null)
            				{
            				System.out.println("Failed to send message to Kafka");
            				}
            			else
            				{
            				System.out.println("✅ Sent to partition " +
            		                result.getRecordMetadata().partition() + " with key " + result.getProducerRecord().key());
            				}});
            			return "Appointment Created Successfully";
            		}
            		else
            		{
            			throw new GlobalException("Error occurred while creating appointment");
            		}
            	}
            	else
            	{
        			throw new ResourceNotFoundException("This slot is already occupied, Try booking for some other slot");
            	}
            }
            else
            {
    			throw new ResourceNotFoundException("Doctor Record Doesnot exists");
            }
		}
		else
		{
			throw new ResourceNotFoundException("Patient Record Doesnot exists");
		}
	}

	@Override
	public Optional<Appointment> findAppointmentById(Integer id) {
		return appointmentRepository.findById(id);
	}

	@Override
	public String updateAppointmentDetails(Appointment appointment) throws ResourceNotFoundException, GlobalException {
		Optional<Appointment> appointmentDb = appointmentRepository.findById(appointment.getAid());
		if(appointmentDb.isEmpty())
		{
			throw new ResourceNotFoundException("Appointment with given id doesn't exists!");
		}
		else
		{
			String newtimeslot = appointment.getTimeslot();
			String oldtimeslot = appointmentRepository.getSlotIdById(appointment.getAid());
			Slot newslot = slotRepository.getSlotByDocIdAndTime(LocalTime.parse(newtimeslot),Integer.parseInt(appointmentDb.get().getDid()));
        	Slot oldslot =  slotRepository.getSlotByDocIdAndTime(LocalTime.parse(oldtimeslot),Integer.parseInt(appointmentDb.get().getDid()));
        	if(!newslot.isBookFlag())
        	{
        		Appointment appointmentnew=appointmentRepository.getById(appointment.getAid());
        		slotRepository.updateSlotDetails(true, newslot.getSid(),Integer.parseInt(appointmentnew.getDid()));
        		slotRepository.updateSlotDetails(false, oldslot.getSid(),Integer.parseInt(appointmentnew.getDid()));
        		appointmentRepository.updateAppointmentTime(newtimeslot, appointment.getAid());
        		
        		int docId= Integer.parseInt(appointmentDb.get().getDid());
    			Doctor doctor = remoteClient.fetchDoctor(docId);
                if(doctor != null)
                {
                	String[] timeAry = doctor.getSlotAvailibility();
                	Set<String> timeLst = new LinkedHashSet<>(Arrays.asList(timeAry));  
            		timeLst.add(oldtimeslot);
            		timeLst.remove(newtimeslot);
            		List<String> timeLstUpdated=timeLst.stream().sorted().collect(Collectors.toList());
            		String[] array = timeLstUpdated.toArray(new String[0]);
            		doctor.setSlotAvailibility(array);
            		String docUpdated =  remoteClient.updateDoctorSlots(doctor);
            		if(docUpdated.equalsIgnoreCase("Slot has been added successfully"))
            		{
            			return "Appointment Updated Successfully";
            		}
            		else
            		{
            			throw new GlobalException("Error occurred while creating appointment");
            		}  
            	}
    			throw new GlobalException("Error Encountered While Updating Appointment");
        	}
        	else
        	{
    			throw new ResourceNotFoundException("This slot is already occupied, Try booking for some other slot");
        	}
			
		}
	}

	@Override
	public String deleteAppointmentById(int aid) throws GlobalException, ResourceNotFoundException {
		Optional<Appointment> appointment = appointmentRepository.findById(aid);
		if(appointment.isEmpty())
		{
			throw new ResourceNotFoundException("Appointment with given id doesn't exists!");
		}
		else
		{
			String oldtimeslot = appointmentRepository.getSlotIdById(aid);
        	Slot oldslot = slotRepository.getSlotByDocIdAndTime(LocalTime.parse(oldtimeslot),Integer.parseInt(appointment.get().getDid()));
        	slotRepository.updateSlotDetails(false, oldslot.getSid(),Integer.parseInt(appointment.get().getDid()));
			appointmentRepository.deleteById(aid); 
			
			int docId= Integer.parseInt(appointment.get().getDid());
			Doctor doctor = remoteClient.fetchDoctor(docId);
            if(doctor != null)
            {
            	String[] timeAry = doctor.getSlotAvailibility();
        		Set<String> timeLst = new LinkedHashSet<>(Arrays.asList(timeAry));            		
        		timeLst.add(oldtimeslot);
        		List<String> timeLstUpdated=timeLst.stream().sorted().collect(Collectors.toList());
        		String[] array = timeLstUpdated.toArray(new String[0]);
        		doctor.setSlotAvailibility(array);
        		String docUpdated = remoteClient.updateDoctorSlots(doctor);
        		if(docUpdated.equalsIgnoreCase("Slot has been added successfully"))
        		{
        			return "Appointment deleted successfully";
        		}
        		else
        		{
        			throw new GlobalException("Error occurred while cancelling appointment");
        		}            
        		}
            else
            {
    			throw new GlobalException("Error Occured While Updating Doctor's Slot");
            }
	       
		}
	}
}
