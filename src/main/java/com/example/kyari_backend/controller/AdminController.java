package com.example.kyari_backend.controller;


import com.example.kyari_backend.dto.AppDtos;
import com.example.kyari_backend.entity.ActivityLog;
import com.example.kyari_backend.entity.Product;
import com.example.kyari_backend.entity.User;
import com.example.kyari_backend.enums.Role;
import com.example.kyari_backend.repository.ActivityLogRepository;
import com.example.kyari_backend.repository.OrderRepository;
import com.example.kyari_backend.repository.ProductRepository;
import com.example.kyari_backend.repository.UserRepository;
import com.example.kyari_backend.service.ActivityLogService;
import com.example.kyari_backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.Map;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.*;



@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final PasswordEncoder encoder;
    private final ProductRepository productRepo;
    private final OrderRepository orderRepo;
    private final UserRepository userRepo;
    private final ActivityLogRepository logRepo;
    private final OrderService orderService;
    private final ActivityLogService logService;
    @Value("${app.upload.dir:uploads/products}")
    private String uploadDir;


    @Value("${app.cloudinary.cloud-name}")
    private String cloudName;

    @Value("${app.cloudinary.upload-preset}")
    private String uploadPreset;



    public AdminController(ProductRepository productRepo, OrderRepository orderRepo, UserRepository userRepo,
                           ActivityLogRepository logRepo, OrderService orderService, ActivityLogService logService,PasswordEncoder encoder) {
        this.productRepo = productRepo;
        this.orderRepo = orderRepo;
        this.userRepo = userRepo;
        this.logRepo = logRepo;
        this.orderService = orderService;
        this.logService = logService;
        this.encoder = encoder;
    }

    @PostMapping("/products")
    public Product addProduct(Authentication auth, @Valid @RequestBody AppDtos.ProductRequest req) {
        User admin = userRepo.findByEmail(auth.getName()).orElseThrow();
        Product p = new Product();
        mapProduct(p, req);
        Product saved = productRepo.save(p);
        logService.log(admin, "PRODUCT_ADDED", "PRODUCT", String.valueOf(saved.getId()), saved.getName());
        return saved;
    }

    @PutMapping("/products/{id}")
    public Product updateProduct(Authentication auth, @PathVariable Long id, @Valid @RequestBody AppDtos.ProductRequest req) {
        User admin = userRepo.findByEmail(auth.getName()).orElseThrow();
        Product p = productRepo.findById(id).orElseThrow();
        mapProduct(p, req);
        Product saved = productRepo.save(p);
        logService.log(admin, "PRODUCT_UPDATED", "PRODUCT", String.valueOf(id), "Price Rs " + saved.getPriceInr());
        return saved;
    }

    @DeleteMapping("/products/{id}")
    public void deleteProduct(Authentication auth, @PathVariable Long id) {
        User admin = userRepo.findByEmail(auth.getName()).orElseThrow();
        productRepo.deleteById(id);
        logService.log(admin, "PRODUCT_DELETED", "PRODUCT", String.valueOf(id), "Deleted product");
    }

    @GetMapping("/inventory/low-stock")
    public List<Product> lowStockAlerts() {
        return productRepo.findLowStockProducts();
    }

    @GetMapping("/orders")
    public Page<AppDtos.OrderResponse> allOrders(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return orderRepo.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
                .map(orderService::toResponse);
    }

//    @GetMapping("/delivery-boys")
//    public List<User> deliveryBoys() {
//        return userRepo.findByRoleAndActiveTrue(Role.DELIVERY_BOY);
//    }



    @PatchMapping("/orders/{id}/assign")
    public AppDtos.OrderResponse assign(Authentication auth, @PathVariable Long id, @Valid @RequestBody AppDtos.AssignDeliveryRequest req) {
        return orderService.assignDeliveryBoy(auth.getName(), id, req.deliveryBoyId());
    }

    @GetMapping("/activity-logs")
    public Page<ActivityLog> logs(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "25") int size) {
        return logRepo.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
    }

    private void mapProduct(Product p, AppDtos.ProductRequest req) {
        p.setName(req.name());
        p.setCategory(req.category());
        p.setPriceInr(req.priceInr());
        p.setMrpInr(req.mrpInr());
        p.setOfferPercent(req.offerPercent() != null ? req.offerPercent() : 0);
        p.setUnitLabel(req.unitLabel());
        p.setDescription(req.description());
        p.setImageUrl(req.imageUrl());
        p.setStockQty(req.stockQty());
        p.setLowStockThreshold(req.lowStockThreshold() != null ? req.lowStockThreshold() : 10);
        p.setAvailable(req.available());
    }



    @PostMapping("/upload-image")
    public Map<String, String> uploadImage(
            @RequestParam("file") MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Please select an image file");
        }

        String url = "https://api.cloudinary.com/v1_1/"
                + cloudName + "/image/upload";

        // Prepare multipart request
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

        body.add("file", new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename() != null
                        ? file.getOriginalFilename()
                        : "photo.jpg";
            }
        });

        body.add("upload_preset", uploadPreset);

        // Create RestClient
        RestClient restClient = RestClient.create();

        // Send image to Cloudinary
        Map<?, ?> response = restClient.post()
                .uri(url)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("secure_url") == null) {
            throw new IllegalStateException("Image upload failed");
        }

        String imageUrl = response.get("secure_url").toString();

        return Map.of("imageUrl", imageUrl);
    }

    @GetMapping("/delivery-boys")
    public List<AppDtos.DeliveryBoyResponse> deliveryBoys() {
        return userRepo.findByRoleAndActiveTrue(Role.DELIVERY_BOY).stream()
                .map(u -> new AppDtos.DeliveryBoyResponse(u.getId(), u.getFullName(), u.getEmail(), u.getMobileNumber()))
                .toList();
    }

    @PostMapping("/delivery-boys")
    public AppDtos.DeliveryBoyResponse addDeliveryBoy(Authentication auth, @Valid @RequestBody AppDtos.RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already registered");
        }
        if (userRepo.existsByMobileNumber(req.mobileNumber())) {
            throw new IllegalArgumentException("Mobile number already registered");
        }
        User admin = userRepo.findByEmail(auth.getName()).orElseThrow();
        User boy = new User();
        boy.setFullName(req.fullName());
        boy.setEmail(req.email());
        boy.setMobileNumber(req.mobileNumber());
        boy.setPasswordHash(encoder.encode(req.password()));
        boy.setAddress(req.address());
        boy.setRole(Role.DELIVERY_BOY);
        User saved = userRepo.save(boy);

        logService.log(admin, "DELIVERY_BOY_ADDED", "USER", String.valueOf(saved.getId()), saved.getEmail());
        return new AppDtos.DeliveryBoyResponse(saved.getId(), saved.getFullName(), saved.getEmail(), saved.getMobileNumber());
    }


//    @PostMapping("/upload-image")
//    public Map<String, String> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
//        if (file.isEmpty()) {
//            throw new IllegalArgumentException("Please select an image file");
//        }
//        String contentType = file.getContentType();
//        if (contentType == null || !contentType.startsWith("image/")) {
//            throw new IllegalArgumentException("Only image files are allowed");
//        }
//
//        // Safe unique filename banana (jaise 8f3a12...jpg)
//        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "photo.jpg";
//        int dotIndex = original.lastIndexOf('.');
//        String ext = (dotIndex >= 0) ? original.substring(dotIndex).toLowerCase() : ".jpg";
//        String fileName = UUID.randomUUID() + ext;
//
//        Path dirPath = Paths.get(uploadDir).toAbsolutePath().normalize();
//        Files.createDirectories(dirPath); // Folder nahi hoga toh khud bana dega
//
//        Path targetPath = dirPath.resolve(fileName);
//        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
//
//        // Sirf clean relative path return karega
//        return Map.of("imageUrl", "/uploads/products/" + fileName);
//    }
}
