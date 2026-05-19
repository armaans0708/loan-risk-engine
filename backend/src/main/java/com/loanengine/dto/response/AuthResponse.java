package com.loanengine.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {
    private String token;
    private String tokenType;
    private String username;
    private String fullName;
    private String role;
    private long expiresIn;
}
