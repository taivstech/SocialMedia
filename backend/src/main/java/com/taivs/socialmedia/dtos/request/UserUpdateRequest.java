package com.taivs.socialmedia.dtos.request;

import java.time.LocalDate;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import com.taivs.socialmedia.validator.DobConstraint;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequest {

    private String bio;

    @JsonProperty("full_name")
    private String fullName;

    @JsonProperty("profile_picture")
    private String profilePicture;

    @JsonProperty("profile_picture_file_id")
    private String profilePictureFileId;

    @JsonProperty("cover_photo")
    private String coverPhoto;

    @JsonProperty("cover_photo_file_id")
    private String coverPhotoFileId;

    @DobConstraint(min = 10, message = "INVALID_DOB")
    private LocalDate dob;

}
