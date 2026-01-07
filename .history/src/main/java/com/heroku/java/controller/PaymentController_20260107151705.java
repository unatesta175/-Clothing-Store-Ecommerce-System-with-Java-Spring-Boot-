package com.heroku.java.controller;

import com.heroku.java.model.Order;
import com.heroku.java.model.OrderItem;
import com.heroku.java.model.Payment;
import com.heroku.java.model.Product;
import com.heroku.java.repository.OrderItemRepository;
import com.heroku.java.repository.OrderRepository;
import com.heroku.java.repository.PaymentRepository;
import com.heroku.java.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
@RequestMapping("/payment")
public class PaymentController {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;

    //https://vast-everglades-29087-d7876e9a353e.herokuapp.com/payment/success?billcode=959li6sc&status_id=1&order_id=37&transaction_id=TP2506280750038181
    @GetMapping("/success")
    @Transactional
    public String handlePaymentSuccess(
            @RequestParam(value = "billcode", required = false) String billCode,
            @RequestParam(value = "status_id", required = false) String statusId,
            @RequestParam(value = "order_id", required = false) String orderId,
            @RequestParam(value = "transaction_id", required = false) String transactionId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (billCode == null || statusId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid payment response.");
            return "redirect:/order/history";
        }

        try {
            // Update payment status based on ToyyibPay response
            String paymentStatus = getPaymentStatus(statusId);

            // Find payment by billcode
            Optional<Payment> paymentOptional = paymentRepository.findByBillcode(billCode);
            if (paymentOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Payment not found.");
                return "redirect:/order/history";
            }

            Payment payment = paymentOptional.get();
            payment.setStatus(paymentStatus);

            // If there's a transaction ID, update it as well
            if (transactionId != null && !transactionId.isEmpty()) {
                payment.setTransactionNo(transactionId);
            }

            paymentRepository.save(payment);

            Order order = payment.getOrder();

            if ("Completed".equals(paymentStatus)) {

                updateProductStock(order, true);

                // Update order status to Processing
                order.setStatus("Processing");
                orderRepository.save(order);

                redirectAttributes.addFlashAttribute("successMessage",
                        "Payment successful! Your order #" + order.getId() + " has been confirmed.");
                return "redirect:/order/view/" + order.getId();

            } else {
                // Payment failed - don't reduce stock
                updateProductStock(order, false);
                // Update order status to Cancelled
                order.setStatus("Cancelled");
                orderRepository.save(order);

                redirectAttributes.addFlashAttribute("errorMessage", "Payment verification failed.");
                return "redirect:/order/view/" + order.getId();

            }

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error processing payment: " + e.getMessage());
            return "redirect:/order/history";
        }
    }

    @PostMapping("/callback")
    @Transactional
    public String handlePaymentCallback(
            @RequestParam(value = "billcode", required = false) String billCode,
            @RequestParam(value = "status_id", required = false) String statusId,
            @RequestParam(value = "order_id", required = false) String orderId,
            @RequestParam(value = "transaction_id", required = false) String transactionId) {

        // This endpoint is called by ToyyibPay for payment notifications
        try {
            if (billCode != null && statusId != null) {
                String paymentStatus = getPaymentStatus(statusId);

                // Find payment by billcode
                Optional<Payment> paymentOptional = paymentRepository.findByBillcode(billCode);
                if (paymentOptional.isPresent()) {
                    Payment payment = paymentOptional.get();

                    // Only update if status is changing (to avoid duplicate processing)
                    if (!payment.getStatus().equals(paymentStatus)) {
                        payment.setStatus(paymentStatus);

                        // If there's a transaction ID, update it
                        if (transactionId != null && !transactionId.isEmpty()) {
                            payment.setTransactionNo(transactionId);
                        }

                        paymentRepository.save(payment);

                        Order order = payment.getOrder();

                        if ("Completed".equals(paymentStatus)) {
                            // Payment successful - reduce product stock
                            updateProductStock(order, true);

                            // Update order status to Processing
                            order.setStatus("Processing");
                            orderRepository.save(order);
                        } else if ("Unpaid".equals(paymentStatus) || "Unknown".equals(paymentStatus)) {
                            // Payment failed - update order status to Cancelled
                            order.setStatus("Cancelled");
                            orderRepository.save(order);
                        }
                    }
                }

                return "OK"; // Send OK response to ToyyibPay
            } else {
                return "FAILED";
            }
        } catch (Exception e) {
            return "ERROR";
        }
    }

    @GetMapping("/failed")
    @Transactional
    public String handlePaymentFailed(
            @RequestParam(value = "billcode", required = false) String billCode,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        try {
            if (billCode != null) {
                // Find payment by billcode
                Optional<Payment> paymentOptional = paymentRepository.findByBillcode(billCode);
                if (paymentOptional.isPresent()) {
                    Payment payment = paymentOptional.get();
                    payment.setStatus("Unpaid");
                    paymentRepository.save(payment);

                    // Update order status to Cancelled
                    Order order = payment.getOrder();
                    order.setStatus("Cancelled");
                    orderRepository.save(order);
                }
            }

            redirectAttributes.addFlashAttribute("errorMessage", "Payment was cancelled or failed.");
            return "redirect:/order/history";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error processing payment failure: " + e.getMessage());
            return "redirect:/order/history";
        }
    }

    /**
     * Updates product stock based on order items
     * @param order The order containing items
     * @param reduceStock If true, reduces stock; if false, increases stock (for returns/cancellations)
     */
    private void updateProductStock(Order order, boolean reduceStock) {
        if (order == null) {
            return;
        }

        // Get order items from the database to ensure we have the latest data
        List<OrderItem> orderItems = orderItemRepository.findByOrder_Id(order.getId());

        for (OrderItem item : orderItems) {
            Product product = item.getProduct();
            if (product != null) {
                int currentStock = product.getStock();
                int quantity = item.getQuantity();

                if (reduceStock) {
                    // Reduce stock for successful payment
                    product.setStock(Math.max(0, currentStock - quantity));
                } else {

                    product.setStock(currentStock);
                }

                productRepository.save(product);
            }
        }
    }

    private String getPaymentStatus(String statusId) {
        // ToyyibPay status mapping
        return switch (statusId) {
            case "1" -> "Completed";
            case "2" -> "Pending";
            case "3" -> "Unpaid";
            default -> "Unknown";
        };F
    }
}