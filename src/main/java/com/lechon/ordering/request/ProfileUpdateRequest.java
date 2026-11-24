package com.lechon.ordering.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// A request DTO: callers can change only these fields, never IDs, passwords or roles.
public class ProfileUpdateRequest {
    @NotBlank @Size(max = 30)
    private String firstName;
    @NotBlank @Size(max = 30)
    private String lastName;
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
}
