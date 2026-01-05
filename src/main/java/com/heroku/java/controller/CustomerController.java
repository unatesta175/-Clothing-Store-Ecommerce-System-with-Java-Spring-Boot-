package com.heroku.java.controller;

import com.heroku.java.model.Cart;
import com.heroku.java.model.Customer;
import com.heroku.java.model.Order;
import com.heroku.java.repository.CartRepository;
import com.heroku.java.repository.CustomerRepository;
import com.heroku.java.repository.OrderRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

//Store image locally or imgbb
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;





@Controller
@RequiredArgsConstructor
public class CustomerController {

    
    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${imgbb.api.key}")
    private String imgbbApiKey;

    @Value("${imgbb.api.url}")
    private String imgbbApiUrl;


    @GetMapping("/login")
    public String login() {
        return "customer/login";
    }

    @GetMapping("/register")
    public String register() {
        return "customer/register";
    }

    @PostMapping("/register")
    public String registerCustomer(
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("confirmpassword") String confirmPassword,
            @RequestParam("phone") String phone,
            @RequestParam("address") String address,
            RedirectAttributes redirectAttributes) {

        // Validate inputs
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
            return "redirect:/register";
        }

        // Validate password strength
//        if (!isPasswordStrong(password)) {
//            redirectAttributes.addFlashAttribute("errorMessage",
//                    "Password must be at least 8 characters, contain upper & lower case letters, a digit, and a special character.");
//            return "redirect:/register";
//        }

        // Validate password confirmation
        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Passwords do not match");
            return "redirect:/register";
        }

        // Check if email already exists
        boolean emailExists = customerRepository.existsByEmail(email);

        if (emailExists) {
            redirectAttributes.addFlashAttribute("errorMessage", "An account with this email already exists");
            return "redirect:/register";
        }

        try {
            // Create new customer with capitalized name
            Customer customer = new Customer();
            customer.setName(capitalize(name));
            customer.setEmail(email);
            customer.setPassword(passwordEncoder.encode(password)
            ); // In a real app, this should be hashed
            customer.setPhone(phone);
            customer.setAddress(capitalize(address));

            Customer savedCustomer = customerRepository.save(customer);

            redirectAttributes.addFlashAttribute("successMessage", "Your account has been registered successfully.");
            return "redirect:/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred during registration. Please try again.");
            return "redirect:/register";
        }
    }


    @PostMapping("/login")
    public String loginCustomer(
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            RedirectAttributes redirectAttributes,
            HttpSession session) {

        // Add validation for empty email or password
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Email and password are required.");
            return "redirect:/login";
        }

        try {
            // Find customer by email
            Optional<Customer> optionalCustomer = customerRepository.findByEmail(email);

            if (optionalCustomer.isPresent()) {
                Customer customer = optionalCustomer.get();

                // Verify password with BCrypt
                if (passwordEncoder.matches(password, customer.getPassword())) {
                    // Successful login - store customer info in session
                    session.setAttribute("customer", customer);

                    // Initialize cart count in session
                    initializeCartCount(customer.getId(), session);

                    // Add a success message
                    redirectAttributes.addFlashAttribute("successMessage", "Logged in successfully.");

                    // Redirect to profile or home page after successful login
                    return "redirect:/";
                } else {
                    // Invalid password
                    redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password");
                    return "redirect:/login";
                }
            } else {
                // Customer not found
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password");
                return "redirect:/login";
            }
        } catch (Exception e) {
            // Handle any unexpected exceptions
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred during login. Please try again.");
            return "redirect:/login";
        }
    }


    @GetMapping("/logout")
    public String logout(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        redirectAttributes.addFlashAttribute("successMessage", "Logged out successfully.");
        return "redirect:/";
    }

    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        // Refresh customer data from the database
        customerRepository.findById(customer.getId())
                .ifPresent(c -> model.addAttribute("customer", c));

        // Fetch only orders with completed payments
        List<Order> completedOrders = orderRepository.findByCustomer_IdAndPayment_StatusOrderByCreatedAtDesc(
                customer.getId(), "Completed");

        // Calculate total spent (now we only have completed payments)
        double totalSpent = completedOrders.stream()
                .mapToDouble(Order::getTotalPrice)
                .sum();

        // Get last order time
        String lastOrderTime = "No completed orders yet";
        if (!completedOrders.isEmpty()) {
            Order lastOrder = completedOrders.get(0); // First order is the most recent
            lastOrderTime = formatTimeAgo(lastOrder.getCreatedAt());
        }

        // Count total completed orders
        int totalOrders = completedOrders.size();

        // Add statistics to model
        model.addAttribute("totalSpent", totalSpent);
        model.addAttribute("lastOrderTime", lastOrderTime);
        model.addAttribute("totalOrders", totalOrders);

        return "customer/profile";
    }




    @PostMapping("/profile")
    public String updateProfile(
            @RequestParam("name") String name,
            @RequestParam("phone") String phone,
            @RequestParam("address") String address,
            @RequestParam(value = "image", required = false) MultipartFile imageFile,
            @RequestParam(value = "existingImage", required = false) String existingImage,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        // Get the current logged-in customer
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        // Validate required fields
        if (name == null || name.isEmpty() || phone == null || phone.isEmpty() || address == null
                || address.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Name, phone number and address are required.");
            return "redirect:/profile";
        }

        try {
            // Refresh customer data from the database
            Optional<Customer> optionalCustomer = customerRepository.findById(customer.getId());
            if (optionalCustomer.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Customer not found");
                return "redirect:/profile";
            }

            customer = optionalCustomer.get();

            // Update basic information
            customer.setName(capitalize(name));
            customer.setPhone(phone);
            customer.setAddress(capitalize(address));

            // Handle image upload if provided
            if (imageFile != null && !imageFile.isEmpty()) {
                // Check image size (300KB = 300 * 1024 bytes)
                if (imageFile.getSize() > 2000 * 1024) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Image size must be less than 2MB.");
                    return "redirect:/profile";
                }

                // Choose which storage method to use (set to true for ImgBB, false for local)
                boolean useImgBB = true; // You can toggle this based on configuration or other factors

                String imageUrl = storeImage(imageFile, customer.getId(), useImgBB);

                if (imageUrl != null) {
                    // Update the image path in the customer object
                    customer.setImage(imageUrl);
                } else {
                    // Image upload failed, keep existing image
                    customer.setImage(existingImage);
                    redirectAttributes.addFlashAttribute("errorMessage", "Failed to upload image, other profile changes saved");
                }
            } else {
                // Keep existing image if no new one was uploaded
                customer.setImage(existingImage);
            }

            // Save the updated customer to the database
            customerRepository.save(customer);

            // Update the customer in the session
            session.setAttribute("customer", customer);

            redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred while updating your profile: " + e.getMessage());
        }

        return "redirect:/profile";
    }


    @GetMapping("/change-password")
    public String showChangePassword(HttpSession session) {
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }
        return "customer/password";
    }

    @PostMapping("/change-password")
    public String changePassword(
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmNewPassword") String confirmNewPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Check if any field is empty
        if (currentPassword == null || currentPassword.trim().isEmpty() ||
                newPassword == null || newPassword.trim().isEmpty() ||
                confirmNewPassword == null || confirmNewPassword.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "All fields are required");
            return "redirect:/change-password";
        }

        Customer customerS = (Customer) session.getAttribute("customer");

        Optional<Customer> optionalCustomer = customerRepository.findById(customerS.getId());

        if (optionalCustomer.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please login first");
            return "redirect:/login";
        }

        Customer customer = optionalCustomer.get();

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, customer.getPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Current password is incorrect");
            return "redirect:/change-password";
        }

        // Validate new password
//        if (!isPasswordStrong(newPassword)) {
//            redirectAttributes.addFlashAttribute("errorMessage",
//                    "Password must be at least 8 characters, contain upper & lower case letters, a digit, and a special character.");
//            return "redirect:/change-password";
//        }

        // Confirm new password
        if (!newPassword.equals(confirmNewPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "New passwords do not match");
            return "redirect:/change-password";
        }

        // Update password
        customer.setPassword(passwordEncoder.encode(newPassword));
        customerRepository.save(customer);

        redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully");
        return "redirect:/change-password";
    }


    private boolean isPasswordStrong(String password) {
        // Password must be at least 8 characters long
        if (password.length() < 8) {
            return false;
        }

        // Password must contain at least one uppercase letter
        if (!password.matches(".*[A-Z].*")) {
            return false;
        }

        // Password must contain at least one lowercase letter
        if (!password.matches(".*[a-z].*")) {
            return false;
        }

        // Password must contain at least one digit
        if (!password.matches(".*\\d.*")) {
            return false;
        }

        // Password must contain at least one special character
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            return false;
        }

        return true;
    }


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
            // ImgBB API key and URL - now from application.properties
            String apiKey = imgbbApiKey;
            String apiUrl = imgbbApiUrl;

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

            // Add API key parameter - now uses injected value
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"key\"").append("\r\n\r\n");
            writer.append(apiKey).append("\r\n");  // <-- Changed here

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

            // Create the request - now uses injected value
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))  // <-- Changed here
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

    // Helper method to initialize cart count in session
    private void initializeCartCount(Long customerId, HttpSession session) {
        try {
            // Find the customer's cart
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customerId);

            if (cartOptional.isPresent()) {
                // If cart exists, set the count to the number of unique items
                Cart cart = cartOptional.get();
                session.setAttribute("cartCount", cart.getCartItemCount());
            } else {
                // If no cart exists, set count to 0
                session.setAttribute("cartCount", 0);
            }
        } catch (Exception e) {
            // If there's an error, default to 0
            session.setAttribute("cartCount", 0);
        }
    }

    // Helper method to format relative time
    private String formatTimeAgo(LocalDateTime pastTime) {
        if (pastTime == null) {
            return "N/A";
        }

        LocalDateTime now = LocalDateTime.now();
        long daysBetween = ChronoUnit.DAYS.between(pastTime, now);

        if (daysBetween == 0) {
            return "Today";
        } else if (daysBetween == 1) {
            return "Yesterday";
        } else if (daysBetween < 7) {
            return daysBetween + " days ago";
        } else if (daysBetween < 30) {
            long weeks = daysBetween / 7;
            return weeks + (weeks == 1 ? " week ago" : " weeks ago");
        } else if (daysBetween < 365) {
            long months = daysBetween / 30;
            return months + (months == 1 ? " month ago" : " months ago");
        } else {
            long years = daysBetween / 365;
            return years + (years == 1 ? " year ago" : " years ago");
        }
    }








}