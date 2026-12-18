package com.luketran.identity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InitializeRequest {
    @NotBlank @Size(max = 200)
    private String username;

    @NotBlank @Size(min = 12, max = 57)
    private String password;

    @NotBlank @Email @Size(max = 200)
    private String email;
}
