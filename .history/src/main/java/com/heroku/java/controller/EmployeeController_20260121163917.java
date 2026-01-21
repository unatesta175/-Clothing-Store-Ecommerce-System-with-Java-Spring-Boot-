package com.heroku.java.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.heroku.java.model.Employee;
import com.heroku.java.repository.EmployeeRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeRepository employeeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("activePage", "Login");

        return "admin/login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        // Get all employees with ADMIN or MANAGER role to show in the manager dropdown
        List<Employee> managers = employeeRepository.findAll();
        model.addAttribute("managers", managers);
        model.addAttribute("activePage", "Register");

        return "admin/register";
    }


    @PostMapping("/register")
    public String registerEmployee(
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("confirmpassword") String confirmPassword,
            @RequestParam("phone") String phone,
            @RequestParam("role") String role,
            @RequestParam(value = "managerId", required = false) Integer managerId,
            RedirectAttributes redirectAttributes) {

        // Validate inputs
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() || phone.isEmpty() || role.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
            return "redirect:/admin/register";
        }


     /*  if (!isPasswordStrong(password)) {
         redirectAttributes.addFlashAttribute("errorMessage",
                 "Password must be at least 8 characters, contain upper & lower case letters, a digit, and a special character.");
          return "redirect:/admin/register";
       }*/

        // Validate password confirmation
        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Passwords do not match");
            return "redirect:/admin/register";
        }

        // Check if email already exists
        boolean emailExists = employeeRepository.existsByEmail(email);

        if (emailExists) {
            redirectAttributes.addFlashAttribute("errorMessage", "An account with this email already exists");
            return "redirect:/admin/register";
        }

        try {
            // Create new employee with capitalized name
            Employee employee = new Employee();
            employee.setName(capitalize(name));
            employee.setEmail(email);
            employee.setPassword(passwordEncoder.encode(password));
            employee.setPhone(phone);
            employee.setRole(role);
            employee.setCreatedAt(LocalDateTime.now());
            employee.setUpdatedAt(LocalDateTime.now());

            // Set manager if provided
            if (managerId != null) {
                employeeRepository.findById(managerId).ifPresent(employee::setManager);
            }

            employeeRepository.save(employee);

            redirectAttributes.addFlashAttribute("successMessage", "Employee account has been registered successfully.");
            return "redirect:/admin/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred during registration. Please try again.");
            return "redirect:/admin/register";
        }
    }

    @PostMapping("/login")
    public String loginEmployee(
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            RedirectAttributes redirectAttributes,
            HttpSession session) {

        if ( email.isEmpty() || password.isEmpty() ) {
            redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
            return "redirect:/admin/login";
        }

        try {
            // Find employee by email
            Optional<Employee> optionalEmployee = employeeRepository.findByEmail(email);

            if (optionalEmployee.isPresent()) {
                Employee employee = optionalEmployee.get();

                // Verify password with BCrypt
                if (passwordEncoder.matches(password, employee.getPassword())) {
                    // Successful login - store employee info in session
                    session.setAttribute("employee", employee);

                    // Add a success message
                    redirectAttributes.addFlashAttribute("successMessage", "Logged in successfully.");

                    // Redirect to dashboard or home page after successful login
                    return "redirect:/admin/dashboard";
                } else {
                    // Invalid password
                    redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password");
                    return "redirect:/admin/login";
                }
            } else {
                // Employee not found
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password");
                return "redirect:/admin/login";
            }
        } catch (Exception e) {
            // Handle any unexpected exceptions
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred during login. Please try again.");
            return "redirect:/admin/login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }


        redirectAttributes.addFlashAttribute("successMessage", "Logged out successfully.");
        return "redirect:/admin/login";
    }



    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {
        // Check if employee is logged in
        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        // Refresh employee data from the database
        Optional<Employee> refreshedEmployee = employeeRepository.findById(employee.getId());

        if (refreshedEmployee.isPresent()) {
            model.addAttribute("employee", refreshedEmployee.get());

            // If the employee has a manager, get the manager details
            if (refreshedEmployee.get().getManager() != null) {
                model.addAttribute("manager", refreshedEmployee.get().getManager());
            }
        }
        model.addAttribute("activePage", "Profile");
        return "admin/profile";
    }

    /**
     * Update employee profile
     */
    @PostMapping("/profile")
    public String updateProfile(
            @RequestParam("id") Integer id,
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("phone") String phone,
            @RequestParam(value = "image", required = false) MultipartFile imageFile,
            @RequestParam("existingImage") String existingImage,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        try {
            // Basic validation
            if (name == null || email == null || phone == null ||
                    name.trim().isEmpty() || email.trim().isEmpty() || phone.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
                return "redirect:/admin/profile";
            }

            // Check if employee exists
            Optional<Employee> optionalEmployee = employeeRepository.findById(id);
            if (!optionalEmployee.isPresent()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Employee not found");
                return "redirect:/admin/profile";
            }

            Employee employee = optionalEmployee.get();

            // Check if email already exists for another employee
            Optional<Employee> employeeWithEmail = employeeRepository.findByEmail(email);
            if (employeeWithEmail.isPresent() && employeeWithEmail.get().getId() != id) {
                redirectAttributes.addFlashAttribute("errorMessage", "Email already in use by another employee");
                return "redirect:/admin/profile";
            }

            // Update employee information
            employee.setName(capitalize(name.trim()));
            employee.setEmail(email.trim());
            employee.setPhone(phone.trim());
            employee.setUpdatedAt(LocalDateTime.now());

            // Handle image upload if a new image is provided
            if (imageFile != null && !imageFile.isEmpty()) {
                String contentType = imageFile.getContentType();
                if (contentType == null || !(contentType.equals("image/png") || contentType.equals("image/jpeg") || contentType.equals("image/jpg"))) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Only PNG, JPG, and JPEG images are allowed.");
                    return "redirect:/admin/profile";
                }

                boolean useImgBB = true;
                String imagePath = storeImage(imageFile, (long) employee.getId(), useImgBB);
                if (imagePath != null) {
                    employee.setImage(imagePath);
                }
            }

            // Save the updated employee
            Employee updatedEmployee = employeeRepository.save(employee);

            // Update the session with the updated employee
            session.setAttribute("employee", updatedEmployee);


            redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully");
            return "redirect:/admin/profile";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred while updating the profile: " + e.getMessage());
            return "redirect:/admin/profile";
        }
    }


    /**
     * Display password change form
     */
    @GetMapping("/change-password")
    public String showPasswordForm(HttpSession session , Model model) {
        // Check if employee is logged in
        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }
        model.addAttribute("activePage", "Change Password");
        return "admin/password";
    }

    /**
     * Update employee password
     */
    @PostMapping("/change-password")
    public String updatePassword(
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Check if employee is logged in
        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        // Validate inputs
        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
            return "redirect:/admin/change-password";  // CHANGED FROM password TO change-password
        }

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, employee.getPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Current password is incorrect");
            return "redirect:/admin/change-password";  // CHANGED FROM password TO change-password
        }

        // Check if new password and confirm password match
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "New password and confirm password do not match");
            return "redirect:/admin/change-password";  // CHANGED FROM password TO change-password
        }

        // Validate password strength
//        if (!isPasswordStrong(newPassword)) {
//            redirectAttributes.addFlashAttribute("errorMessage",
//                    "Password must be at least 8 characters long and include uppercase, lowercase, number, and special character");
//            return "redirect:/admin/change-password";  // CHANGED FROM password TO change-password
//        }

        try {
            // Update password
            employee.setPassword(passwordEncoder.encode(newPassword));
            employee.setUpdatedAt(LocalDateTime.now());

            // Save the updated employee
            Employee updatedEmployee = employeeRepository.save(employee);

            // Update the session with the updated employee
            session.setAttribute("employee", updatedEmployee);

            redirectAttributes.addFlashAttribute("successMessage", "Password updated successfully");
            return "redirect:/admin/change-password";  // CHANGED FROM password TO change-password

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred while updating the password");
            return "redirect:/admin/change-password";  // CHANGED FROM password TO change-password
        }
    }


    /**
     * Display list of all employees
     */
    @GetMapping({"/employee"})
    public String listEmployees(Model model, HttpSession session) {
        // Set active page for sidebar highlighting
        session.setAttribute("activePage", "Employees");

        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        // Get all employees from repository
        List<Employee> employees = employeeRepository.findAll();
        model.addAttribute("employees", employees);

        model.addAttribute("activePage", "Employee List");
        return "admin/employee/index";
    }

    /**
     * Display employee creation form
     */
    @GetMapping("/employee/create")
    public String showCreateForm(Model model, HttpSession session) {
        session.setAttribute("activePage", "Employees");
        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        // Get list of potential managers (could be filtered to only Admins if needed)
        List<Employee> managers = employeeRepository.findAll();
        model.addAttribute("employeeList", managers);
        model.addAttribute("activePage", "Register Employee");
        return "admin/employee/create";
    }

    /**
     * Handles employee creation requests
     */
    @PostMapping("/employee/create")
    public String createEmployee(
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("phone") String phone,
            @RequestParam("role") String role,
            @RequestParam("password") String password,
            @RequestParam(value = "admin_id", required = false) Integer managerId,
            RedirectAttributes redirectAttributes) {

        try {
            // Trim all string inputs to remove whitespace
            name = name != null ? name.trim() : null;
            email = email != null ? email.trim() : null;
            phone = phone != null ? phone.trim() : null;
            role = role != null ? role.trim() : null;
            password = password != null ? password.trim() : null;

            // Validate required fields
            if (name == null || email == null || phone == null || role == null ||
                    name.isEmpty() || email.isEmpty() || phone.isEmpty() || role.isEmpty() ||
                    managerId == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
                return "redirect:/admin/employee/create";
            }

            // Phone number validation
            if (!phone.matches("\\d+")) {
                redirectAttributes.addFlashAttribute("errorMessage", "Phone number must contain only numbers");
                return "redirect:/admin/employee/create";
            }

            // Check if password is provided
            if (password == null || password.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Password is required for new employees");
                return "redirect:/admin/employee/create";
            }

            // Check if email already exists
            if (employeeRepository.existsByEmail(email)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Email already exists");
                return "redirect:/admin/employee/create";
            }

            // Create new employee
            Employee employee = new Employee();
            employee.setName(capitalize(name));
            employee.setEmail(email);
            employee.setPhone(phone);
            employee.setRole(role);
            employee.setPassword(passwordEncoder.encode(password)); // Hash the password

            // Set manager if provided
            if (managerId != null && managerId > 0) {
                Optional<Employee> manager = employeeRepository.findById(managerId);
                manager.ifPresent(employee::setManager);
            }

            // Save the employee
            employeeRepository.save(employee);

            redirectAttributes.addFlashAttribute("successMessage", "Employee created successfully");
            return "redirect:/admin/employee";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
            return "redirect:/admin/employee/create";
        }
    }

    /**
     * Handles employee update requests
     */
    @PostMapping("/employee/edit")
    public String updateEmployee(
            @RequestParam("id") Integer id,
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("phone") String phone,
            @RequestParam("role") String role,
            @RequestParam(value = "admin_id", required = false) Integer managerId,
            @RequestParam(value = "image", required = false) MultipartFile imageFile,
            @RequestParam(value = "existingImage", required = false) String existingImage,
            RedirectAttributes redirectAttributes) {

        try {
            // Trim all string inputs to remove whitespace
            name = name != null ? name.trim() : null;
            email = email != null ? email.trim() : null;
            phone = phone != null ? phone.trim() : null;
            role = role != null ? role.trim() : null;

            // Validate required fields
            if (name == null || email == null || phone == null || role == null ||
                    name.isEmpty() || email.isEmpty() || phone.isEmpty() || role.isEmpty() ||
                    managerId == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
                return "redirect:/admin/employee/edit/" + id;
            }

            // Phone number validation
            if (!phone.matches("\\d+")) {
                redirectAttributes.addFlashAttribute("errorMessage", "Phone number must contain only numbers");
                return "redirect:/admin/employee/edit/" + id;
            }

            // Find the employee to update
            Optional<Employee> optionalEmployee = employeeRepository.findById(id);

            if (optionalEmployee.isPresent()) {
                Employee employee = optionalEmployee.get();
                employee.setName(capitalize(name));
                employee.setPhone(phone);
                employee.setRole(role);

                // Set manager if provided
                if (managerId != null && managerId > 0) {
                    // Prevent employee from being their own manager
                    if (managerId.equals(employee.getId())) {
                        redirectAttributes.addFlashAttribute("errorMessage", "Employee cannot be their own manager");
                        return "redirect:/admin/employee/edit/" + id;
                    }

                    Optional<Employee> manager = employeeRepository.findById(managerId);
                    manager.ifPresent(employee::setManager);
                } else {
                    // If no manager selected or value is empty, set to null
                    employee.setManager(null);
                }

                // Handle image upload if a new image is provided
                if (imageFile != null && !imageFile.isEmpty()) {
                    String contentType = imageFile.getContentType();
                    if (contentType == null || !(contentType.equals("image/png") || contentType.equals("image/jpeg") || contentType.equals("image/jpg"))) {
                        redirectAttributes.addFlashAttribute("errorMessage", "Only PNG, JPG, and JPEG images are allowed.");
                        return "redirect:/admin/employee/edit/" + id;
                    }

                    String imagePath = storeImage(imageFile, (long) employee.getId(), true);
                    employee.setImage(imagePath);
                } else if (existingImage != null && !existingImage.isEmpty()) {
                    // Keep existing image
                    employee.setImage(existingImage);
                }

                // Save the updated employee
                employeeRepository.save(employee);
                redirectAttributes.addFlashAttribute("successMessage", "Employee updated successfully");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Employee not found");
            }

            return "redirect:/admin/employee";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
            return "redirect:/admin/employee/edit/" + id;
        }
    }

    /**
     * Display employee view page
     */
    @GetMapping("/employee/view/{id}")
    public String showViewForm(@PathVariable("id") Integer id, Model model, HttpSession session,
                               RedirectAttributes redirectAttributes) {

        Employee employeex = (Employee) session.getAttribute("employee");
        if (employeex == null) {
            return "redirect:/admin/login";
        }

        session.setAttribute("activePage", "Employees");

        Optional<Employee> optionalEmployee = employeeRepository.findById(id);

        if (optionalEmployee.isPresent()) {
            Employee employee = optionalEmployee.get();
            model.addAttribute("selectedEmployee", employee);
            model.addAttribute("activePage", "View Employee");
            return "admin/employee/view";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Employee not found");
            return "redirect:/admin/employee";
        }
    }

    /**
     * Display employee edit form
     */
    @GetMapping("/employee/edit/{id}")

    public String showEditForm(@PathVariable("id") Integer id, Model model, HttpSession session,
                               RedirectAttributes redirectAttributes) {

        Employee employeex = (Employee) session.getAttribute("employee");
        if (employeex == null) {
            return "redirect:/admin/login";
        }

        session.setAttribute("activePage", "Employees");

        Optional<Employee> optionalEmployee = employeeRepository.findById(id);

        if (optionalEmployee.isPresent()) {
            Employee employee = optionalEmployee.get();
            model.addAttribute("selectedEmployee", employee);

            // Get list of potential managers (exclude the current employee)
            List<Employee> managers = employeeRepository.findAll()
                    .stream()
                    .filter(emp -> emp.getId() != id)
                    .toList();

            model.addAttribute("employeeList", managers);
            model.addAttribute("activePage", "Edit Employee");
            return "admin/employee/edit";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Employee not found");
            return "redirect:/admin/employee";
        }
    }

    /**
     * Delete an employee
     */
    @GetMapping("/employee/delete/{id}")
    public String deleteEmployee(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            Optional<Employee> optionalEmployee = employeeRepository.findById(id);

            if (optionalEmployee.isPresent()) {
                Employee employee = optionalEmployee.get();

                // Check if this employee is a manager for other employees
                // If yes, you might want to handle this situation accordingly

                employeeRepository.delete(employee);
                redirectAttributes.addFlashAttribute("successMessage", "Employee deleted successfully");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Employee not found");
            }

            return "redirect:/admin/employee";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting employee: " + e.getMessage());
            return "redirect:/admin/employee";
        }
    }




    // Helper method to capitalize names
    private String capitalize(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }

        StringBuilder result = new StringBuilder();
        String[] words = name.split("\\s+");

        for (String word : words) {
            if (!word.isEmpty()) {
                // Capitalize first letter and make the rest lowercase
                result.append(word.substring(0, 1).toUpperCase())
                        .append(word.substring(1).toLowerCase())
                        .append(" ");
            }
        }

        return result.toString().trim();
    }

    private String storeImageLocally(MultipartFile imageFile, Long customerId) {
        try {
            String uploadDir = "uploads/customers/";
            String fileName = customerId + "_" + StringUtils.cleanPath(imageFile.getOriginalFilename());
            Path uploadPath = Paths.get(uploadDir);

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            try (InputStream inputStream = imageFile.getInputStream()) {
                Path filePath = uploadPath.resolve(fileName);
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);

                // Return the path that will be used in HTML
                return "/uploads/customers/" + fileName;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }


    private String uploadImageToImgBB(MultipartFile imageFile, Long customerId) {
        try {
            // ImgBB API key and URL
            String apiKey = "c98a4966f36b4e68e191da3291236b30";
            String apiUrl = "https://api.imgbb.com/1/upload";

            // Create a temporary file from the MultipartFile
            File tempFile = File.createTempFile("upload_", "_temp");
            imageFile.transferTo(tempFile);

            // Prepare the multipart request
            HttpClient httpClient = HttpClient.newBuilder().build();

            // Build the multipart body
            String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();

            // Build the request body
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(baos, StandardCharsets.UTF_8), true);

            // Add API key parameter
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"key\"").append("\r\n\r\n");
            writer.append(apiKey).append("\r\n");

            // Add image file
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"image\"; filename=\"")
                    .append(imageFile.getOriginalFilename()).append("\"").append("\r\n");
            writer.append("Content-Type: ").append(imageFile.getContentType()).append("\r\n\r\n");
            writer.flush();

            // Write the file data
            Files.copy(tempFile.toPath(), baos);
            writer.append("\r\n");

            // End of multipart
            writer.append("--").append(boundary).append("--").append("\r\n");
            writer.flush();

            // Create the request
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(baos.toByteArray()))
                    .build();

            // Send the request and handle response
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            // Delete temporary file
            tempFile.delete();

            // Parse the JSON response to get the image URL
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode rootNode = objectMapper.readTree(response.body());

            if (rootNode.has("data") && rootNode.get("data").has("url")) {
                return rootNode.get("data").get("url").asText();
            } else {
                throw new RuntimeException("Failed to upload image to ImgBB: " + response.body());
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }


    private String storeImage(MultipartFile imageFile, Long customerId, boolean useImgBB) {
        if (useImgBB) {
            return uploadImageToImgBB(imageFile, customerId);
        } else {
            return storeImageLocally(imageFile, customerId);
        }
    }
}