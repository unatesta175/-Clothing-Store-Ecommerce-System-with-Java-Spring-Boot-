package com.heroku.java.controller;

import com.heroku.java.model.*;
import com.heroku.java.repository.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Value;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class OrderController {

    @Value("${toyyibpay.secret.key}")
    private String toyyibpaySecretKey;

    @Value("${toyyibpay.category.code}")
    private String toyyibpayCategoryCode;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;

    @PostMapping("/order")
    public String placeOrder(
            @RequestParam("action") String action,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!"placeOrder".equalsIgnoreCase(action)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid action specified.");
            return "redirect:/cart/checkout";
        }

        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            // Get customer's cart
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customer.getId());
            if (cartOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Your cart is empty.");
                return "redirect:/cart";
            }

            Cart cart = cartOptional.get();
            List<CartItem> cartItems = cartItemRepository.findByCart_Id(cart.getId());

            if (cartItems.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Your cart is empty.");
                return "redirect:/cart";
            }

            // Check stock availability before processing order
            StringBuilder stockErrorMessage = new StringBuilder();
            boolean hasStockError = false;

            for (CartItem cartItem : cartItems) {
                Product product = cartItem.getProduct();
                if (cartItem.getQuantity() > product.getStock()) {
                    hasStockError = true;
                    stockErrorMessage.append("Product '")
                            .append(product.getName())
                            .append("' has insufficient stock. Available: ")
                            .append(product.getStock())
                            .append(", Requested: ")
                            .append(cartItem.getQuantity())
                            .append(". ");
                }
            }

            if (hasStockError) {
                redirectAttributes.addFlashAttribute("errorMessage", stockErrorMessage.toString().trim());
                return "redirect:/cart/checkout";
            }

            // Calculate total amount
            double totalAmount = cart.getTotalPrice();

            // Create order
            Order newOrder = new Order();
            newOrder.setCustomer(customer);
            newOrder.setStatus("Unpaid");
            newOrder.setTotalPrice(totalAmount);
            newOrder.setCreatedAt(LocalDateTime.now());
            newOrder.setUpdatedAt(LocalDateTime.now());

            Order savedOrder = orderRepository.save(newOrder);

            // Convert cart items to order items
            List<OrderItem> orderItems = new ArrayList<>();
            for (CartItem cartItem : cartItems) {
                OrderItem orderItem = new OrderItem(
                        savedOrder,
                        cartItem.getProduct(),
                        cartItem.getQuantity(),
                        cartItem.getPrice());
                orderItems.add(orderItem);
            }

            // Save order items
            orderItemRepository.saveAll(orderItems);

            // Update product quantities (reduce stock)
            // for (CartItem cartItem : cartItems) {
            // Product product = cartItem.getProduct();
            // product.setStock(product.getStock() - cartItem.getQuantity());
            // productRepository.save(product);
            // }

            // Clear the cart after successful order
            cartItemRepository.deleteByCart_Id(cart.getId());

            cartRepository.delete(cart);

            // Update cart count in session
            session.setAttribute("cartCount", 0);

            // ========== TOYYIBPAY INTEGRATION ==========

            // Convert amount to cents (multiply by 100)
            // For testing, use a small amount
            Double testMoneyAmount = 1.0;
            int amountInCents = (int) (testMoneyAmount * 100);

            // Prepare ToyyibPay data
            Map<String, String> toyyibPayData = new HashMap<>();
            toyyibPayData.put("userSecretKey", toyyibpaySecretKey);
            toyyibPayData.put("categoryCode", toyyibpayCategoryCode);
            toyyibPayData.put("billName", "Order #" + savedOrder.getId());
            toyyibPayData.put("billDescription",
                    "Payment for order #" + savedOrder.getId() + " amount RM" + String.format("%.2f", totalAmount));
            toyyibPayData.put("billPriceSetting", "1");
            toyyibPayData.put("billPayorInfo", "1");
            toyyibPayData.put("billAmount", String.valueOf(amountInCents));
            toyyibPayData.put("billReturnUrl",
                    "https://vast-everglades-29087-d7876e9a353e.herokuapp.com/payment/success");
            toyyibPayData.put("billCallbackUrl",
                    "https://vast-everglades-29087-d7876e9a353e.herokuapp.com/payment/callback");
            /*
             * toyyibPayData.put("billReturnUrl", "http://localhost:5000/payment/success");
             * toyyibPayData.put("billCallbackUrl",
             * "http://localhost:5000/payment/callback");
             */
            toyyibPayData.put("billExternalReferenceNo", String.valueOf(savedOrder.getId()));
            toyyibPayData.put("billTo", customer.getName());
            toyyibPayData.put("billEmail", customer.getEmail());
            toyyibPayData.put("billPhone", customer.getPhone() != null ? customer.getPhone() : "");
            toyyibPayData.put("billSplitPayment", "0");
            toyyibPayData.put("billSplitPaymentArgs", "");
            toyyibPayData.put("billPaymentChannel", "0");

            // Create ToyyibPay bill using HTTP client
            String billCode = createToyyibPayBill(toyyibPayData);

            if (billCode != null && !billCode.isEmpty()) {
                // Create payment record
                Payment payment = new Payment();
                payment.setAmount(totalAmount);
                payment.setStatus("Unpaid");
                payment.setMethod("ToyyibPay");
                payment.setBillcode(billCode);
                payment.setOrder(savedOrder);
                payment.setCreatedAt(LocalDateTime.now());
                payment.setUpdatedAt(LocalDateTime.now());

                // Save payment to database
                paymentRepository.save(payment);

                // Set success message
                redirectAttributes.addFlashAttribute("successMessage",
                        "Order created successfully! Order ID: #" + savedOrder.getId());

                // Redirect to ToyyibPay payment page
                return "redirect:https://toyyibpay.com/" + billCode;
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Error creating payment gateway bill.");
                return "redirect:/cart/checkout";
            }

        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error processing order: " + e.getMessage());
            return "redirect:/cart/checkout";
        }
    }

    private String createToyyibPayBill(Map<String, String> data) {
        try {
            // Create URL connection
            URL url = new URL("https://toyyibpay.com/index.php/api/createBill");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            // Build POST data
            StringBuilder postData = new StringBuilder();
            for (Map.Entry<String, String> entry : data.entrySet()) {
                if (postData.length() > 0) {
                    postData.append('&');
                }
                postData.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
                postData.append('=');
                postData.append(URLEncoder.encode(entry.getValue(), "UTF-8"));
            }

            // Send POST data
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = postData.toString().getBytes("UTF-8");
                os.write(input, 0, input.length);
            }

            // Read response
            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
            }

            // Parse JSON response
            String jsonResponse = response.toString();

            // Simple JSON parsing to extract BillCode
            if (jsonResponse.contains("BillCode")) {
                int startIndex = jsonResponse.indexOf("\"BillCode\":\"") + 12;
                int endIndex = jsonResponse.indexOf("\"", startIndex);
                if (startIndex > 11 && endIndex > startIndex) {
                    return jsonResponse.substring(startIndex, endIndex);
                }
            }

            return null;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @GetMapping("/order")
    public String viewOrders(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            List<Order> orders = orderRepository.findByCustomer_IdOrderByCreatedAtDesc(customer.getId());
            model.addAttribute("orders", orders);
            return "customer/order/index";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading orders: " + e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("order/view/{id}")
    public String viewOrderDetails(
            @PathVariable("id") int orderId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            // Fetch the order and check if it belongs to the customer
            Optional<Order> orderOptional = orderRepository.findById(orderId);
            if (orderOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
                return "redirect:/order";
            }

            Order order = orderOptional.get();

            // Security check - make sure order belongs to the logged-in customer
            if (!order.getCustomer().getId().equals(customer.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "You do not have permission to view this order.");
                return "redirect:/order";
            }

            List<OrderItem> orderItems = orderItemRepository.findByOrder_Id(orderId);
            Payment payment = paymentRepository.findByOrder_Id(orderId);
            double subTotalPrice = order.getTotalPrice();

            model.addAttribute("order", order);
            model.addAttribute("orderItems", orderItems);
            model.addAttribute("payment", payment);
            model.addAttribute("subTotalPrice", subTotalPrice);

            // Add customer to the model to avoid using session in Thymeleaf
            model.addAttribute("customer", customer);

            return "customer/order/view";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading order details: " + e.getMessage());
            return "redirect:/order";
        }
    }

    /*
     * @GetMapping("/history")
     * public String viewOrderHistory(HttpSession session, Model model,
     * RedirectAttributes redirectAttributes) {
     * Customer customer = (Customer) session.getAttribute("customer");
     * if (customer == null) {
     * return "redirect:/login";
     * }
     * 
     * try {
     * List<Order> orders =
     * orderRepository.findByCustomer_IdOrderByCreatedAtDesc(customer.getId());
     * model.addAttribute("orders", orders);
     * return "customer/order-history";
     * } catch (Exception e) {
     * redirectAttributes.addFlashAttribute("errorMessage",
     * "Error loading order history: " + e.getMessage());
     * return "redirect:/";
     * }
     * }
     */

    @GetMapping("order/receipt/{id}")
    public String generateReceipt(
            @PathVariable("id") int orderId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            Optional<Order> orderOptional = orderRepository.findById(orderId);
            if (orderOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
                return "redirect:/order";
            }

            Order order = orderOptional.get();

            // Security check - make sure order belongs to the logged-in customer
            if (!order.getCustomer().getId().equals(customer.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "You do not have permission to view this receipt.");
                return "redirect:/order";
            }

            List<OrderItem> orderItems = orderItemRepository.findByOrder_Id(orderId);
            Payment payment = paymentRepository.findByOrder_Id(orderId);

            model.addAttribute("order", order);
            model.addAttribute("customer", customer);
            model.addAttribute("orderItems", orderItems);
            model.addAttribute("payment", payment);

            return "customer/order/receipt";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error generating receipt: " + e.getMessage());
            return "redirect:/order";
        }
    }

    // Admin functionalities

    @GetMapping("/admin/orders")
    public String viewOrderList(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Check admin authentication (replace with your actual admin authentication
        // check)
        Employee employeex = (Employee) session.getAttribute("employee");
        if (employeex == null) {
            return "redirect:/admin/login";
        }

        try {
            List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc();
            model.addAttribute("orders", orders);
            model.addAttribute("activePage", "Order List");
            return "admin/order/index";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading orders: " + e.getMessage());
            return "redirect:/admin/dashboard";
        }
    }

    @GetMapping("/admin/order/view/{id}")
    public String viewOrder(
            @PathVariable("id") int orderId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        try {
            Optional<Order> orderOptional = orderRepository.findById(orderId);
            if (orderOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
                return "redirect:/admin/orders";
            }

            Order order = orderOptional.get();
            List<OrderItem> orderItems = orderItemRepository.findByOrder_Id(orderId);

            model.addAttribute("order", order);
            model.addAttribute("orderItems", orderItems);
            model.addAttribute("activePage", "View Order");
            return "admin/order/view";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading order: " + e.getMessage());
            return "redirect:/admin/orders";
        }
    }

    @GetMapping("/admin/order/edit/{id}")
    public String updateOrder(
            @PathVariable("id") int orderId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        try {
            Optional<Order> orderOptional = orderRepository.findById(orderId);
            if (orderOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
                return "redirect:/admin/orders";
            }

            Order order = orderOptional.get();
            List<OrderItem> orderItems = orderItemRepository.findByOrder_Id(orderId);

            model.addAttribute("order", order);
            model.addAttribute("orderItems", orderItems);
            model.addAttribute("activePage", "Edit Order");
            return "admin/order/edit";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading order: " + e.getMessage());
            return "redirect:/admin/orders";
        }
    }

    @PostMapping("/admin/order/edit")
    public String updateStatus(
            @RequestParam("orderId") int orderId,
            @RequestParam("status") String status,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Check admin authentication
        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        try {
            Optional<Order> orderOptional = orderRepository.findById(orderId);
            if (orderOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
                return "redirect:/admin/orders";
            }

            Order order = orderOptional.get();
            order.setStatus(status);
            order.setLastEditedBy(employee);
            order.setUpdatedAt(LocalDateTime.now());
            
            // Set deliveredAt timestamp when status is changed to Delivered
            if ("Delivered".equalsIgnoreCase(status)) {
                order.setDeliveredAt(LocalDateTime.now());
            }

            orderRepository.save(order);

            redirectAttributes.addFlashAttribute("successMessage", "Order status updated successfully!");
            return "redirect:/admin/orders";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating order status: " + e.getMessage());
            return "redirect:/admin/orders";
        }
    }

    @GetMapping("/admin/order/receipt/{id}")
    public String generateReceiptAdmin(
            @PathVariable("id") int orderId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Employee employee = (Employee) session.getAttribute("employee");
        if (employee == null) {
            return "redirect:/admin/login";
        }

        try {
            Optional<Order> orderOptional = orderRepository.findById(orderId);
            if (orderOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
                return "redirect:/admin/orders";
            }

            Order order = orderOptional.get();

            Customer customer = order.getCustomer();
            List<OrderItem> orderItems = orderItemRepository.findByOrder_Id(orderId);
            Payment payment = paymentRepository.findByOrder_Id(orderId);

            model.addAttribute("order", order);
            model.addAttribute("customer", customer);
            model.addAttribute("orderItems", orderItems);
            model.addAttribute("payment", payment);

            return "admin/order/receipt";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error generating receipt: " + e.getMessage());
            return "redirect:/admin/order";
        }
    }
}