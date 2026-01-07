package com.heroku.java.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.heroku.java.model.Bottomwear;
import com.heroku.java.model.Customer;
import com.heroku.java.model.Product;
import com.heroku.java.model.Topwear;
import com.heroku.java.repository.ProductRepository;

import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
import java.util.UUID;

@Controller

@RequiredArgsConstructor
public class ProductController {

    private final ProductRepository productRepository;
    private static final String UPLOAD_DIR = "src/main/resources/static/uploads/products/";
    private static final boolean USE_IMGBB = true; // Set to true if you want to use ImgBB

    @Value("${imgbb.api.key}")
    private String imgbbApiKey;

    @Value("${imgbb.api.url}")
    private String imgbbApiUrl;



    @GetMapping("/product-catalog")
    public String displayProductCatalogue(Model model) {
        List<Product> products = productRepository.findProductCatalogue();
        model.addAttribute("products", products);
        return "customer/product/index"; // This should match your view name for product catalog
    }


    @GetMapping("/product/{id}")
    public String product(@PathVariable Long id, Model model, HttpSession session) {
        // Find the product by id
        Optional<Product> productOpt = productRepository.findById(id);

        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            model.addAttribute("product", product);

            // Find all variants (products with the same name but different sizes)
            List<Product> productVariants = productRepository.findByNameContainingIgnoreCase(product.getName());
            model.addAttribute("prodVars", productVariants);

            // For specialized product types (Topwear or Bottomwear)
            if (product instanceof Topwear) {
                Topwear topwear = (Topwear) product;
                model.addAttribute("productcollarType", topwear.getCollarType());
            } else if (product instanceof Bottomwear) {
                Bottomwear bottomwear = (Bottomwear) product;
                model.addAttribute("productfitType", bottomwear.getFitType());
            }

            return "customer/product/view";
        } else {
            // Product not found, redirect to products page
            return "redirect:/product-catalog";
        }
    }



    @GetMapping("/admin/products")
    public String listProducts(Model model, HttpSession session) {
        // Check if user is logged in
        if (session.getAttribute("employee") == null) {
            return "redirect:/admin/login";
        }

        List<Product> products = productRepository.findAll();
        model.addAttribute("products", products);
        model.addAttribute("activePage", "Product List");
        return "admin/product/index";
    }

    @GetMapping("/admin/products/create")
    public String showCreateForm(Model model, HttpSession session) {
        // Check if user is logged in
        if (session.getAttribute("employee") == null) {
            return "redirect:/admin/login";
        }

        // Get distinct product names for dropdown
        List<String> productNames = productRepository.findDistinctProductNames();
        model.addAttribute("prodList", productNames);
        model.addAttribute("activePage", "Create Product");
        return "admin/product/create";
    }

    @PostMapping("/admin/products/create")
    @Transactional
    public String createProduct(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "otherName", required = false) String otherName,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "size", required = false) String size,
            @RequestParam(value = "price", required = false, defaultValue = "0") double price,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "stock", required = false, defaultValue = "0") int stock,
            @RequestParam(value = "collarType", required = false) String collarType,
            @RequestParam(value = "fitType", required = false) String fitType,
            @RequestParam(value = "image", required = false) MultipartFile imageFile,
            RedirectAttributes redirectAttributes) {

        try {
            // Handle product name
            String productName = (name != null && !name.equals("otherName")) ? name : otherName;

            // Image size validation (Max 2MB)
            if (imageFile != null && !imageFile.isEmpty()) {
                long maxFileSize = 2 * 1024 * 1024; // 2MB in bytes
                if (imageFile.getSize() > maxFileSize) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Image size must be less than 2MB.");
                    return "redirect:/admin/products/create";
                }
            }

            // Validate all required fields
            if (productName == null || productName.isEmpty() ||
                    type == null || type.isEmpty() ||
                    category == null || category.isEmpty() ||
                    size == null || size.isEmpty() ||
                    price <= 0 ||
                    stock < 0 ||
                    imageFile == null || imageFile.isEmpty() ||
                    ("Topwear".equals(type) && (collarType == null || collarType.isEmpty())) ||
                    ("Bottomwear".equals(type) && (fitType == null || fitType.isEmpty()))) {

                redirectAttributes.addFlashAttribute("errorMessage", "All fields are required. Please fill in all fields.");
                return "redirect:/admin/products/create";
            }


            // Create product based on type
            Product product;
            if ("Topwear".equals(type)) {
                Topwear topwear = new Topwear();
                topwear.setCollarType(collarType);
                product = topwear;
            } else if ("Bottomwear".equals(type)) {
                Bottomwear bottomwear = new Bottomwear();
                bottomwear.setFitType(fitType);
                product = bottomwear;
            } else {
                product = new Product();
            }

            // Set common properties
            product.setName(productName);
            product.setType(type);
            product.setCategory(category);
            product.setSize(size);
            product.setPrice(price);
            product.setDescription(description);
            product.setStock(stock);
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(LocalDateTime.now());

            // Save product to get an ID
            Product savedProduct = productRepository.save(product);

            // Upload image and get path (after we have an ID)
            if (!imageFile.isEmpty()) {
                String imagePath = storeImage(imageFile, savedProduct.getId(), USE_IMGBB);
                savedProduct.setImage(imagePath);
                productRepository.save(savedProduct);
            }

            redirectAttributes.addFlashAttribute("successMessage", "Product created successfully!");
            return "redirect:/admin/products";



        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error creating product: " + e.getMessage());
            return "redirect:/admin/products/create";
        }
    }


    @GetMapping("/admin/products/view/{id}")
    public String showViewForm(@PathVariable("id") Long id, Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        // Check if user is logged in
        if (session.getAttribute("employee") == null) {
            return "redirect:/admin/login";
        }

        Optional<Product> productOptional = productRepository.findById(id);
        if (productOptional.isPresent()) {
            Product product = productOptional.get();
            model.addAttribute("product", product);
            model.addAttribute("activePage", "View Product");
            return "admin/product/view";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Product not found!");
            return "redirect:/admin/products";
        }
    }

    @GetMapping("/admin/products/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model, HttpSession session , RedirectAttributes redirectAttributes) {
        // Check if user is logged in
        if (session.getAttribute("employee") == null) {
            return "redirect:/admin/login";
        }

        Optional<Product> productOptional = productRepository.findById(id);
        if (productOptional.isPresent()) {
            Product product = productOptional.get();
            model.addAttribute("product", product);
            model.addAttribute("activePage", "Edit Product");
            return "admin/product/edit";
        } else {

            redirectAttributes.addFlashAttribute("errorMessage", "Product not found!");
            return "redirect:/admin/products";
        }
    }

    @PostMapping("/admin/products/update")
    @Transactional
    public String updateProduct(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "size", required = false) String size,
            @RequestParam(value = "price", required = false, defaultValue = "0") double price,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "stock", required = false, defaultValue = "0") int stock,
            @RequestParam(value = "collarType", required = false) String collarType,
            @RequestParam(value = "fitType", required = false) String fitType,
            @RequestParam(value = "image", required = false) MultipartFile imageFile,
            @RequestParam(value = "existingImage", required = false) String existingImage,
            RedirectAttributes redirectAttributes) {

        try {
            // Validate required ID
            if (id == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Product ID is missing.");
                return "redirect:/admin/products";
            }

            // Validate all required fields
            if (name == null || name.isEmpty() ||
                    type == null || type.isEmpty() ||
                    category == null || category.isEmpty() ||
                    size == null || size.isEmpty() ||
                    price <= 0 ||
                    stock < 0 ||
                    ("Topwear".equals(type) && (collarType == null || collarType.isEmpty())) ||
                    ("Bottomwear".equals(type) && (fitType == null || fitType.isEmpty()))) {

                redirectAttributes.addFlashAttribute("errorMessage", "All fields are required. Please fill in all fields.");
                return "redirect:/admin/products/edit/" + id;
            }


            // Find existing product
            Optional<Product> existingProductOpt = productRepository.findById(id);
            if (!existingProductOpt.isPresent()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Product not found!");
                return "redirect:/admin/products";
            }

            Product existingProduct = existingProductOpt.get();
            String currentType = existingProduct.getType();

            // Check if product type is being changed - not allowed
            if (!type.equals(currentType)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Changing product type is not allowed. Please create a new product instead.");
                return "redirect:/admin/products/edit/" + id;
            }

            // Update existing product of the same type
            if ("Topwear".equals(type) && existingProduct instanceof Topwear) {
                ((Topwear) existingProduct).setCollarType(collarType);
            } else if ("Bottomwear".equals(type) && existingProduct instanceof Bottomwear) {
                ((Bottomwear) existingProduct).setFitType(fitType);
            }

            // Update common properties
            existingProduct.setName(name);
            existingProduct.setCategory(category);
            existingProduct.setSize(size);
            existingProduct.setPrice(price);
            existingProduct.setDescription(description);
            existingProduct.setStock(stock);
            existingProduct.setUpdatedAt(LocalDateTime.now());

            // Handle image
            if (!imageFile.isEmpty()) {
                // Image size validation (Max 2MB)
                long maxFileSize = 2 * 1024 * 1024; // 2MB in bytes
                if (imageFile.getSize() > maxFileSize) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Image size must be less than 2MB.");
                    return "redirect:/admin/products/edit/" + id;
                }

                // Delete old image if exists
                if (existingProduct.hasImage()) {
                    deleteImage(existingProduct.getImage());
                }

                String imagePath = storeImage(imageFile, id, USE_IMGBB);
                existingProduct.setImage(imagePath);
            }



            productRepository.save(existingProduct);

            redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully!");
            return "redirect:/admin/products";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating product: " + e.getMessage());
            return "redirect:/admin/products/edit/" + id;
        }
    }


    @GetMapping("/admin/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            Optional<Product> productOptional = productRepository.findById(id);
            if (productOptional.isPresent()) {
                Product product = productOptional.get();

                // Check if product is referenced in any orders
                if (productRepository.isProductReferencedInOrders(id)) {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Cannot delete product '" + product.getName() + "' because it's referenced in orders. Products that have been ordered cannot be deleted.");
                    return "redirect:/admin/products";
                }


                // Delete image file if exists
                if (product.hasImage()) {
                    deleteImage(product.getImage());
                }

                productRepository.deleteById(id);
                redirectAttributes.addFlashAttribute("successMessage", "Product deleted successfully!");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Product not found!");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting product: " + e.getMessage());
        }
        return "redirect:/admin/products";
    }

    // Helper method to upload image - using the storeImage method
    private String uploadImage(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return null;
        }

        // Use a random ID for new products that don't have an ID yet
        Long tempId = UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE;
        return storeImage(file, tempId, USE_IMGBB);
    }

    // Helper method to delete image
    private void deleteImage(String imagePath) {
        if (imagePath != null && !imagePath.isEmpty()) {
            try {
                // Handle both local and ImgBB images
                if (imagePath.startsWith("http")) {
                    // For ImgBB images, we can't delete them via API with free account
                    return;
                }

                // For local images
                // Extract filename from path
                String filename = imagePath.substring(imagePath.lastIndexOf('/') + 1);
                Path filePath = Paths.get(UPLOAD_DIR + filename);

                // Delete if exists
                if (Files.exists(filePath)) {
                    Files.delete(filePath);
                }
            } catch (IOException e) {
                // Log error
                System.err.println("Error deleting image: " + e.getMessage());
            }
        }
    }

    private String storeImageLocally(MultipartFile imageFile, Long productId) {
        try {
            // Create directory if not exists
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Generate unique filename using product ID
            String originalFilename = StringUtils.cleanPath(imageFile.getOriginalFilename());
            String fileName = productId + "_" + originalFilename;
            Path filePath = uploadPath.resolve(fileName);

            // Save file
            try (InputStream inputStream = imageFile.getInputStream()) {
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }

            // Return path relative to context
            return "/uploads/products/" + fileName;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private String uploadImageToImgBB(MultipartFile imageFile, Long productId) {
        try {
            // Prepared multipart request
            HttpClient httpClient = HttpClient.newBuilder().build();

            // Build the multipart body
            String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();

            // Build the request body
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(baos, StandardCharsets.UTF_8), true);

            // Add API key parameter
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"key\"").append("\r\n\r\n");
            writer.append(imgbbApiKey).append("\r\n");

            // Add image file
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"image\"; filename=\"")
                    .append(imageFile.getOriginalFilename()).append("\"").append("\r\n");
            writer.append("Content-Type: ").append(imageFile.getContentType()).append("\r\n\r\n");
            writer.flush();

            // Create temporary file and write file data
            File tempFile = File.createTempFile("upload_", "_temp");
            imageFile.transferTo(tempFile);
            Files.copy(tempFile.toPath(), baos);
            writer.append("\r\n");

            // End of multipart
            writer.append("--").append(boundary).append("--").append("\r\n");
            writer.flush();

            // Create the request
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(imgbbApiUrl))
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

    private String storeImage(MultipartFile imageFile, Long productId, boolean useImgBB) {
        if (useImgBB) {
            return uploadImageToImgBB(imageFile, productId);
        } else {
            return storeImageLocally(imageFile, productId);
        }
    }
}