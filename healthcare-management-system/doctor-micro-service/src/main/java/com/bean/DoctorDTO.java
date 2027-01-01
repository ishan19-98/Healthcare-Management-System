package com.bean;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.groups.Default;

public class DoctorDTO {

	/** Rules for updates, where fields may be left out. */
	public interface OnUpdate {
	}

	@NotNull
	@Positive(message = "Id should be positive")	
	public Integer did;
	
	@NotBlank(message = "Name is a mandatory field.")
	public String dname;
	
	@Positive(message = "Age should be greater than 0")
	public Integer age;
	
	@Min(value = 1000000000L, message = "Phone number should have 10 digits", groups = { Default.class, OnUpdate.class })
	@Max(value = 9999999999L, message = "Phone number should have 10 digits", groups = { Default.class, OnUpdate.class })
	public Long phoneno;
	public String[] slotAvailibility; 
	
	// Flag to indicate if slots creation is pending
    private Boolean slotsPending = false;

	public Integer getDid() {
		return did;
	}

	public void setDid(Integer did) {
		this.did = did;
	}

	public String getDname() {
		return dname;
	}

	public void setDname(String dname) {
		this.dname = dname;
	}

	public Integer getAge() {
		return age;
	}

	public void setAge(Integer age) {
		this.age = age;
	}

	public Long getPhoneno() {
		return phoneno;
	}

	public void setPhoneno(Long phoneno) {
		this.phoneno = phoneno;
	}

	public String[] getSlotAvailibility() {
		return slotAvailibility;
	}

	public void setSlotAvailibility(String[] slotAvailibility) {
		this.slotAvailibility = slotAvailibility;
	}

	public Boolean getSlotsPending() {
		return slotsPending;
	}

	public void setSlotsPending(Boolean slotsPending) {
		this.slotsPending = slotsPending;
	}
	
	
	
}