package com.taivs.socialmedia.dtos.request;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshRequest {
    private String accessToken; // Optional: old access token to blacklist (or pass via Authorization header)
}

