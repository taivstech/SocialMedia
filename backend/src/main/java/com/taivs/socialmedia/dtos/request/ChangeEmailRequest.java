package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangeEmailRequest {
    
    @NotBlank(message = "New email is required")
    @Email(message = "Email must be valid")
    @JsonProperty("new_email")
    private String newEmail;
    
    @NotBlank(message = "Password is required for verification")
    @Size(min = 8, message = "PASSWORD_INVALID")
    private String password;
}

