package com.taivs.socialmedia.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupRequest {
    
    @NotBlank(message = "Group name cannot be blank")
    private String name;
    
    private String description;
    
    @Pattern(regexp = "PUBLIC|PRIVATE", message = "Privacy must be PUBLIC or PRIVATE")
    private String privacy;
}

