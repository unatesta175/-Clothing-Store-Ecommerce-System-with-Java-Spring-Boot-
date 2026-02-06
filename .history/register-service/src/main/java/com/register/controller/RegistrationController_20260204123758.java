package com.register.controller;

import com.register.dto.CustomerRegistrationDto;
import com.register.model.Customer;
import com.register.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/register")
public class RegistrationController {

    @Autowired
    private RegistrationService registrationService;

    @PostMapping("/auth")
    public ResponseEntity<?> registerCustomer(@Valid @RequestBody CustomerRegistrationDto dto) {
        try {
            System.out.println("Received registration request for: " + dto.getEmail());
            
            Customer customer = registrationService.registerCustomer(dto);
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Registration successful");
            response.put("customerId", customer.getId());
            response.put("email", customer.getEmail());
            
            System.out.println("Registration successful for: " + dto.getEmail());
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("Registration failed: " + e.getMessage());
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "register-service");
        return ResponseEntity.ok(response);
    }
}
