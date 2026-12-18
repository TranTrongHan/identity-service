package com.luketran.identity.controller;

import com.luketran.identity.dto.request.InitializeRequest;
import com.luketran.identity.service.SetupService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class SetupController {
    private final SetupService setupService;

    @Hidden
    @PostMapping("/Setup/Initialize")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void initialize(@RequestHeader(value = "X-Setup-Secret", required = false) String secret,
                           @Valid @RequestBody InitializeRequest input) {
        setupService.initialize(secret, input);
    }
}
