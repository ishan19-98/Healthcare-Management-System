package com.bean;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;

public class PatientDTO {

	/** Rules for updates, where every field except the id may be left out. */
	public interface OnUpdate {
	}

	@NotNull(groups = { Default.class, OnUpdate.class })
	@Positive(message = "Id should be positive", groups = { Default.class, OnUpdate.class })
	private Integer pid;
	
	@NotBlank(message = "Name is a mandatory field.")
	@Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Name should not be blank.", groups = OnUpdate.class)
	private String pname;
	
	@NotNull(message = "Age is a mandatory field.")
	@Positive(message = "Age should be greater than 0", groups = { Default.class, OnUpdate.class })
	@Max(value = 120, message = "Age should not be more than 120", groups = { Default.class, OnUpdate.class })
	private Integer age;
	
	@NotNull(message = "Phone number is a mandatory field.")
	@Min(value = 1000000000L, message = "Phone number should have 10 digits", groups = { Default.class, OnUpdate.class })
	@Max(value = 9999999999L, message = "Phone number should have 10 digits", groups = { Default.class, OnUpdate.class })
	private Long phoneno;
	
	public Integer getPid() {
		return pid;
	}
	public void setPid(Integer pid) {
		this.pid = pid;
	}
	public String getPname() {
		return pname;
	}
	public void setPname(String pname) {
		this.pname = pname;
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
	
	
}
