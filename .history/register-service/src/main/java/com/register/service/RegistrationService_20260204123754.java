package com.register.service;

import com.register.dto.CustomerRegistrationDto;
import com.register.model.Customer;
import com.register.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RegistrationService {

    @Autowired
    private CustomerRepository customerRepository;

    public Customer registerCustomer(CustomerRegistrationDto dto) {
        // Check if email already exists
        if (customerRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email already registered: " + dto.getEmail());
        }

        // Create new customer
        Customer customer = new Customer();
        customer.setName(dto.getName());
        customer.setEmail(dto.getEmail());
        customer.setPassword(dto.getPassword()); // Note: In production, hash the password!
        customer.setPhone(dto.getPhone());
        customer.setAddress(dto.getAddress());

        return customerRepository.save(customer);
    }
}
