package com.taivs.socialmedia.dtos.response;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {
    private UUID id;
    private String username;
    private String email;
    
    @JsonProperty("full_name")
    private String fullName;

    @JsonProperty("show_online")
    private Boolean showOnline;

    private String bio;
    private LocalDate dob;
    
    @JsonProperty("profile_picture")
    private String profilePicture;

    @JsonProperty("cover_photo")
    private String coverPhoto;

    private String location;
    
    private Set<RoleResponse> roles;
}

