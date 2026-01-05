package com.heroku.java.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.heroku.java.model.*;
import com.heroku.java.repository.*;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin")
public class DashboardController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private  EmployeeRepository employeeRepository;


    @GetMapping({"", "/", "/index", "/dashboard"})
    public String dashboard(Model model, HttpSession session) {
        // Check if user is logged in
        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        // Refresh employee data from the database
        employeeRepository.findById(employee.getId())
                .ifPresent(e -> model.addAttribute("employee", e));

        try {
            // Get dashboard statistics
            long successOrdersTotal = orderRepository.countByStatus("Delivered");
            long newOrdersTotal = orderRepository.countByStatus("Processing");
            long productsTotal = productRepository.count();
            long customersTotal = customerRepository.count();

            // Get all new orders
            List<Order> orders = orderRepository.findByStatus("Processing");

            // Add to model
            model.addAttribute("successOrdersTotal", successOrdersTotal);
            model.addAttribute("newOrdersTotal", newOrdersTotal);
            model.addAttribute("productsTotal", productsTotal);
            model.addAttribute("customersTotal", customersTotal);
            model.addAttribute("orders", orders);
            model.addAttribute("activePage", "Dashboard");

            // Get date info for any date-based features
            LocalDate today = LocalDate.now();
            int currentMonth = today.getMonthValue();
            String currentMonthName = today.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
            int currentYear = today.getYear();
            int startYearForDropdown = 2023;

            model.addAttribute("currentMonth", currentMonth);
            model.addAttribute("currentMonthName", currentMonthName);
            model.addAttribute("currentYear", currentYear);
            model.addAttribute("startYearForDropdown", startYearForDropdown);

            return "admin/index";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error loading dashboard: " + e.getMessage());
            return "admin/error";
        }
    }

    @GetMapping("/location")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getLocationData() {
        try {
            // Define state codes mapping
            Map<String, String> stateCodeMap = new HashMap<>();
            stateCodeMap.put("JOHOR", "my01");
            stateCodeMap.put("KEDAH", "my02");
            stateCodeMap.put("KELANTAN", "my03");
            stateCodeMap.put("MELAKA", "my04");
            stateCodeMap.put("NEGERI SEMBILAN", "my05");
            stateCodeMap.put("PAHANG", "my06");
            stateCodeMap.put("PULAU PINANG", "my07");
            stateCodeMap.put("PERAK", "my08");
            stateCodeMap.put("PERLIS", "my09");
            stateCodeMap.put("SELANGOR", "my10");
            stateCodeMap.put("TERENGGANU", "my11");
            stateCodeMap.put("SABAH", "my12");
            stateCodeMap.put("SARAWAK", "my13");
            stateCodeMap.put("KUALA LUMPUR", "my14");
            stateCodeMap.put("PUTRAJAYA", "my15");

            // Get all customers with orders (excluding failed orders)
            List<Order> validOrders = orderRepository.findByPayment_Status("Completed");


            // Process customers by location
            List<Map<String, Object>> locationData = stateCodeMap.entrySet().stream()
                    .map(entry -> {
                        String stateName = entry.getKey();
                        String stateCode = entry.getValue();

                        // Count customers in this state
                        long count = validOrders.stream()
                                .filter(order -> {
                                    String address = order.getCustomer().getAddress().toUpperCase();
                                    return address.contains(stateName);
                                })
                                .count();

                        Map<String, Object> record = new HashMap<>();
                        record.put("state", stateName);
                        record.put("code", stateCode);
                        record.put("count", count);
                        return record;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(locationData);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}