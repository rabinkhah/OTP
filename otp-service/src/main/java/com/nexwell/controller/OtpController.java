package com.nexwell.controller;

import com.nexwell.service.OtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class OtpController {

    @Autowired
    private OtpService otpService;

    @Operation(
        summary = "Send OTP to a user's email",
        description = "Generates a 6-digit OTP and sends it to the provided email address. The OTP will be valid for 5 minutes."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "OTP sent successfully", content = @Content(mediaType = "text/plain")),
        @ApiResponse(responseCode = "400", description = "Email is required", content = @Content),
        @ApiResponse(responseCode = "500", description = "Internal server error (e.g., email sending failed)", content = @Content)
    })
    @PostMapping(value = "/api/otp/send", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> sendOtp(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        if (email == null || email.isEmpty()) {
            return ResponseEntity.badRequest().body("Error: Email is required.");
        }
        otpService.sendOtpToEmail(email);
        return ResponseEntity.ok("OTP sent successfully to " + email);
    }


    @Operation(
        summary = "Verify an OTP code",
        description = "Verifies the OTP code provided by the user against the one stored in the system."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "OTP verified successfully", content = @Content(mediaType = "text/plain")),
        @ApiResponse(responseCode = "400", description = "Email and code are required", content = @Content),
        @ApiResponse(responseCode = "401", description = "Invalid or expired OTP", content = @Content)
    })
    @PostMapping(value = "/api/otp/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> verifyOtp(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String code = request.get("code");

        if (email == null || code == null) {
            return ResponseEntity.badRequest().body("Error: Email and code are required.");
        }

        boolean isValid = otpService.verifyOtp(email, code);

        if (isValid) {
            return ResponseEntity.ok("OTP verified successfully!");
        } else {
            return ResponseEntity.status(401).body("Invalid or expired OTP.");
        }
    }
}