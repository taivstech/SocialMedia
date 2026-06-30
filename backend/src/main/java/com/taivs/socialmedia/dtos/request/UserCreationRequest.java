package com.taivs.socialmedia.dtos.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.validator.DobConstraint;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserCreationRequest {
    @Size(max = 255, message = "USERNAME_INVALID")
    private String username;

    @Size(max = 255, message = "INVALID_PASSWORD")
    private String password;

    private String email;

    @Size(max = 255, message = "FULLNAME_INVALID")
    @JsonProperty("full_name")
    private String fullName;

    @DobConstraint(min = 10, message = "INVALID_DOB")
    private LocalDate dob;

    private String location;
}

