package com.eventbooking.event_booking_platform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.eventbooking.event_booking_platform.model.Role;

public class RegisterRequest {
	
	@NotBlank @Size(max = 120)
	private String name;
	@NotBlank @Email @Size(max = 255)
	private String email;
	@NotBlank @Size(min = 8, max = 72)
	private String password;
	private Role role;
	
	public String getName() {
		return name;
	}
	public String getEmail() {
		return email;
	}
	public String getPassword() {
		return password;
	}
	public void setName(String name) {
		this.name = name;
	}
	public void setEmail(String email) {
		this.email = email;
	}
	public void setPassword(String password) {
		this.password = password;
	}
	public Role getRole() {
		return role;
	}
	public void setRole(Role role) {
		this.role = role;
	}
}
