package com.heroku.java.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.heroku.java.dto.CustomerRegistrationDto;

@Controller
public class MicroserviceController {

    @Autowired
    private RestTemplate restTemplate;
    private final String REGISTRATION_SERVICE_URL = "https://register-service-expose-446d4b69a897.herokuapp.com/api/register/auth";
  /*  private final String REGISTRATION_SERVICE_URL = "http://localhost:5003/api/register/auth";*/
    public
    @GetMapping("/register/auth")
     String showRegistrationForm(Model model) {
        model.addAttribute("customer", new CustomerRegistrationDto());
        return "customer/microservice/register";
    }

    @PostMapping("/register/auth")
    public String registerCustomer(@ModelAttribute("customer") CustomerRegistrationDto registrationDto,
                                   RedirectAttributes redirectAttributes) {
        try {
            System.out.println("Attempting to register customer with microservice: " + registrationDto.getEmail());

            // Setup headers for JSON content
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Create a request entity with your DTO and headers
            HttpEntity<CustomerRegistrationDto> requestEntity = new HttpEntity<>(registrationDto, headers);

            // Use exchange method instead of postForObject
            ResponseEntity<Object> responseEntity = restTemplate.exchange(
                    REGISTRATION_SERVICE_URL,
                    HttpMethod.POST,
                    requestEntity,
                    Object.class
            );

            System.out.println("Registration successful: " + responseEntity.getBody());
            redirectAttributes.addFlashAttribute("successMessage", "Registration successful! Please login.");
            return "redirect:/login";
        } catch (Exception e) {
            System.err.println("Registration failed: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();

            String errorMessage = "Registration failed: ";
            if (e.getMessage().contains("403")) {
                errorMessage += "Registration service denied access. Please contact support.";
            } else {
                errorMessage += e.getMessage();
            }

            redirectAttributes.addFlashAttribute("errorMessage", errorMessage);
            return "redirect:/register/auth";
        }
    }
}