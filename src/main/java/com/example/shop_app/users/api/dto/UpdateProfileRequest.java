package com.example.shop_app.users.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
public class UpdateProfileRequest {

    @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String lastName;

    @Size(max = 30)
    private String phone;

    @JsonIgnore
    private boolean firstNameProvided;

    @JsonIgnore
    private boolean lastNameProvided;

    @JsonIgnore
    private boolean phoneProvided;

    @JsonSetter("firstName")
    public void setFirstName(String firstName){
        this.firstName = firstName;
        this.firstNameProvided = true;
    }

    @JsonSetter("lastName")
    public void setLastName(String lastName){
        this.lastName = lastName;
        this.lastNameProvided = true;
    }

    @JsonSetter("phone")
    public void setPhone(String phone){
        this.phone = phone;
        this.phoneProvided = true;
    }

}
