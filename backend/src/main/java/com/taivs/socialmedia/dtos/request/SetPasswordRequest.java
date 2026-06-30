package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SetPasswordRequest {

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "PASSWORD_INVALID")
    String password;

    @NotBlank(message = "Confirm password is required")
    @JsonProperty("confirm_password")
    String confirmPassword;
}

