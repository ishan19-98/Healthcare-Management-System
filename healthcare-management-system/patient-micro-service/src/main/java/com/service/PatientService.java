package com.service;

import java.io.IOException;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bean.PatientDTO;
import com.exception.ConflictException;
import com.exception.GlobalException;
import com.exception.ResourceNotFoundException;

public interface PatientService {

	public String storePatient(PatientDTO patientDto) throws GlobalException, ConflictException;
	
	public PatientDTO findPatientById(Integer id) throws ResourceNotFoundException;
	
	public List<PatientDTO> findPatientsByPhoneNumber(Long phoneno);
	
	public String updatePatientDetails(PatientDTO patientDto) throws ResourceNotFoundException;
	
	public Page<PatientDTO> findAllPatients(Pageable pageable);
	
	public List<PatientDTO> getAllPatients();

	public String predictPatientAvailability(int distanceFromClinicKm, int previousNumberOfAppointments,
			int pastNoShowCount) throws IOException;
		
}
