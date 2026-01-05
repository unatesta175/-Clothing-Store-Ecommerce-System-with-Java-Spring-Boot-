package com.heroku.java.controller;

import com.heroku.java.model.Cart;
import com.heroku.java.model.CartItem;
import com.heroku.java.model.CartItemPK;
import com.heroku.java.model.Customer;
import com.heroku.java.model.Product;
import com.heroku.java.repository.CartItemRepository;
import com.heroku.java.repository.CartRepository;
import com.heroku.java.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cart")
public class CartController {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    @GetMapping
    public String viewCart(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customer.getId());

            // If cart doesn't exist, create a new one
            Cart cart = cartOptional.orElseGet(() -> {
                Cart newCart = new Cart();
                newCart.setCustomer(customer);
                return cartRepository.save(newCart);
            });

            List<CartItem> cartItems = cartItemRepository.findByCart_Id(cart.getId());
            Double subTotalPrice = cart.getTotalPrice(); // Using the new helper method

            model.addAttribute("cartItems", cartItems);
            session.setAttribute("cartCount", cart.getCartItemCount());
            model.addAttribute("subTotalPrice", subTotalPrice);

            return "customer/cart";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading cart: " + e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/checkout")
    public String checkout(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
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

            // Check stock availability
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
                            .append(", Please reduce the quantity of this item")
                            .append(". ");
                }
            }

            if (hasStockError) {
                redirectAttributes.addFlashAttribute("errorMessage", stockErrorMessage.toString().trim());
                return "redirect:/cart";
            }

            Double subTotalPrice = cart.getTotalPrice();

            model.addAttribute("cartItems", cartItems);
            model.addAttribute("subTotalPrice", subTotalPrice);

            return "customer/checkout";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error processing checkout: " + e.getMessage());
            return "redirect:/cart";
        }
    }

    @GetMapping("/delete")
    public String deleteCartItem(
            @RequestParam("cid") int cartId,
            @RequestParam("pid") int productId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customer.getId());
            if (cartOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Cart not found.");
                return "redirect:/cart";
            }

            Cart cart = cartOptional.get();

            // Security check - make sure the cart belongs to the customer
            if (cart.getId() != cartId) {
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid cart operation.");
                return "redirect:/cart";
            }

            cartItemRepository.deleteByCart_IdAndProduct_Id(cartId, (long) productId);

            // Update cart count in session
            int updatedCount = cart.getCartItemCount();
            session.setAttribute("cartCount", updatedCount);


            redirectAttributes.addFlashAttribute("successMessage", "Item successfully deleted.");
            return "redirect:/cart";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting item: " + e.getMessage());
            return "redirect:/cart";
        }
    }

    @GetMapping("/clear")
    public String clearCart(HttpSession session, RedirectAttributes redirectAttributes) {
        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customer.getId());
            if (cartOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Cart not found.");
                return "redirect:/cart";
            }

            Cart cart = cartOptional.get();
            cartItemRepository.deleteByCart_Id(cart.getId());

            // Update cart count in session
            session.setAttribute("cartCount", 0);

            redirectAttributes.addFlashAttribute("successMessage", "Cart successfully cleared!");
            return "redirect:/cart";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error clearing cart: " + e.getMessage());
            return "redirect:/cart";
        }
    }

    @PostMapping("/add")
    public String addToCart(
            @RequestParam("productId") int productId,
            @RequestParam("quantity") int quantity,
            @RequestParam("price") double price,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            // Get or create cart
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customer.getId());
            Cart cart = cartOptional.orElseGet(() -> {
                Cart newCart = new Cart();
                newCart.setCustomer(customer);
                return cartRepository.save(newCart);
            });

            // Get product to check stock
            Optional<Product> productOptional = productRepository.findById((long) productId);
            if (productOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Product not found.");
                return "redirect:/product/" + productId;
            }

            Product product = productOptional.get();

            // Check if product is out of stock
            if (product.getStock() <= 0) {
                // Check if all variants of this product are out of stock
                int variantsWithStock = 0;
                List<Product> variants = productRepository.findByNameContainingIgnoreCase(product.getName());
                for (Product variant : variants) {
                    if (variant.getStock() > 0) {
                        variantsWithStock++;
                    }
                }

                if (variantsWithStock == 0) {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Sorry, all variants of '" + product.getName() + "' are currently out of stock.");
                } else {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Sorry, '" + product.getName() + "' in size '" + product.getSize() + "' is currently out of stock. Please try a different size.");
                }
                return "redirect:/product/" + productId;
            }

            // Check if item already exists in cart
            Optional<CartItem> existingItemOptional = cartItemRepository.findByCart_IdAndProduct_Id(cart.getId(), product.getId());

            if (existingItemOptional.isPresent()) {
                // Update existing item
                CartItem existingItem = existingItemOptional.get();
                int currentCartQuantity = existingItem.getQuantity();
                int totalRequestedQuantity = currentCartQuantity + quantity;

                // Validate total quantity against stock
                if (totalRequestedQuantity > product.getStock()) {
                    int maxCanAdd = product.getStock() - currentCartQuantity;
                    if (maxCanAdd <= 0) {
                        redirectAttributes.addFlashAttribute("errorMessage",
                                "You already have the maximum available quantity (" +
                                        currentCartQuantity + ") for '" + product.getName() + "' in your cart.");
                    } else {
                        redirectAttributes.addFlashAttribute("errorMessage",
                                "Cannot add " + quantity + " more items of '" + product.getName() + "'. " +
                                        "You currently have " + currentCartQuantity + " in cart. " +
                                        "You can add " + maxCanAdd + " more (Total stock: " + product.getStock() + ").");
                    }
                    return "redirect:/product/" + productId;
                }

                existingItem.setQuantity(totalRequestedQuantity);
                existingItem.setPrice(price);
                cartItemRepository.save(existingItem);
            } else {
                // Validate new quantity against stock
                if (quantity > product.getStock()) {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Cannot add " + quantity + " items of '" + product.getName() + "'. " +
                                    "Only " + product.getStock() + " items available in stock.");
                    return "redirect:/product/" + productId;
                }

                // Add new item to cart
                CartItem item = new CartItem(cart, product, quantity);
                item.setPrice(price);
                cartItemRepository.save(item);
            }

            // Update cart count in session
            int updatedCount = cart.getCartItemCount();
            session.setAttribute("cartCount", updatedCount);

            redirectAttributes.addFlashAttribute("successMessage",
                    quantity + " item(s) of '" + product.getName() + "' successfully added to cart.");
            return "redirect:/cart";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error adding item to cart: " + e.getMessage());
            return "redirect:/product/" + productId;
        }
    }

    @PostMapping("/update")
    public String updateCartItem(
            @RequestParam("pid") int productId,
            @RequestParam("quantity") int quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Customer customer = (Customer) session.getAttribute("customer");
        if (customer == null) {
            return "redirect:/login";
        }

        try {
            Optional<Cart> cartOptional = cartRepository.findByCustomer_Id(customer.getId());
            if (cartOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Cart not found.");
                return "redirect:/cart";
            }

            Cart cart = cartOptional.get();

            // Validate stock availability before updating
            Optional<Product> productOptional = productRepository.findById((long) productId);
            if (productOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Product not found.");
                return "redirect:/cart";
            }

            Product product = productOptional.get();

            // Check if product is out of stock
            if (product.getStock() <= 0) {
                // Check if all variants of this product are out of stock
                int variantsWithStock = 0;
                List<Product> variants = productRepository.findByNameContainingIgnoreCase(product.getName());
                for (Product variant : variants) {
                    if (variant.getStock() > 0) {
                        variantsWithStock++;
                    }
                }

                if (variantsWithStock == 0) {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Sorry, all variants of '" + product.getName() + "' are currently out of stock.");
                } else {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Sorry, '" + product.getName() + "' in size '" + product.getSize() + "' is currently out of stock. Please try a different size.");
                }
                return "redirect:/cart";
            }

            if (quantity > product.getStock()) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Cannot update quantity. Only " + product.getStock() +
                                " items available in stock for " + product.getName() + ".");
                return "redirect:/cart";
            }

            // Additional validation for negative or zero quantities
            if (quantity <= 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Quantity must be greater than 0.");
                return "redirect:/cart";
            }

            // Find and update the cart item
            Optional<CartItem> cartItemOptional = cartItemRepository.findByCart_IdAndProduct_Id(cart.getId(), product.getId());
            if (cartItemOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Item not found in cart.");
                return "redirect:/cart";
            }

            CartItem cartItem = cartItemOptional.get();
            cartItem.setQuantity(quantity);
            cartItemRepository.save(cartItem);

            // Update cart count in session
            int updatedCount = cart.getCartItemCount();
            session.setAttribute("cartCount", updatedCount);

            redirectAttributes.addFlashAttribute("successMessage", "Item successfully updated.");
            return "redirect:/cart";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating cart: " + e.getMessage());
            return "redirect:/cart";
        }
    }
}