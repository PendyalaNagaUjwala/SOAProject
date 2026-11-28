package com.klu.soa.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;

import com.klu.soa.dto.AuthResponse;
import com.klu.soa.dto.ApiResponse;
import com.klu.soa.dto.LoginRequest;
import com.klu.soa.dto.RecordOrderRequest;
import com.klu.soa.dto.SignupRequest;
import com.klu.soa.dto.UpdateOrderStatusRequest;
import com.klu.soa.dto.UserProfileResponse;
import com.klu.soa.entity.User;
import com.klu.soa.entity.UserOrder;
import com.klu.soa.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        return new ResponseEntity<>(userService.signup(request), HttpStatus.CREATED);
    }

    @PostMapping("/signup/delivery-partner")
    public ResponseEntity<AuthResponse> signupDeliveryPartner(@Valid @RequestBody SignupRequest request) {
        return new ResponseEntity<>(userService.signupDeliveryPartner(request), HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @GetMapping("/me")
    public UserProfileResponse getMyProfile(Authentication authentication) {
        return userService.getProfile(authentication.getName());
    }

    @GetMapping("/me/orders")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer JWT token: Bearer <customer-token>", required = true, schema = @Schema(type = "string"))
    public List<UserOrder> getMyOrders(Authentication authentication) {
        return userService.getMyOrders(authentication.getName());
    }

    @PostMapping("/me/orders")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer JWT token: Bearer <customer-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<UserOrder>> recordOrder(Authentication authentication,
                                                 @RequestBody RecordOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>("Order history added successfully",
                        userService.recordOrder(authentication.getName(), request)));
    }

    @PatchMapping("/me/orders/{orderId}/status")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer JWT token: Bearer <customer-token>", required = true, schema = @Schema(type = "string"))
    public ApiResponse<UserOrder> updateMyOrderStatus(Authentication authentication, @PathVariable Long orderId,
                                         @RequestBody UpdateOrderStatusRequest request) {
        return new ApiResponse<>("Order status updated successfully",
                userService.updateMyOrderStatus(authentication.getName(), orderId, request));
    }

    @PatchMapping("/order-history/{orderId}/status")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ApiResponse<UserOrder> updateOrderStatusForAdmin(@PathVariable Long orderId,
                                               @RequestBody UpdateOrderStatusRequest request) {
        return new ApiResponse<>("Order history status updated successfully",
                userService.updateOrderStatusForAdmin(orderId, request));
    }

    @GetMapping
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }

    @GetMapping("/customers")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public List<User> getCustomers() {
        return userService.getCustomers();
    }

    @GetMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/email/{email}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<User> getUserByEmail(@PathVariable String email) {
        return userService.getUserByEmail(email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<User>> createUser(@Valid @RequestBody User user) {
        return new ResponseEntity<>(new ApiResponse<>("User added successfully",
                userService.createUser(user)), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<User>> updateUser(@PathVariable Long id, @Valid @RequestBody User user) {
        return userService.updateUser(id, user)
                .map(updatedUser -> ResponseEntity.ok(new ApiResponse<>(
                        "User updated successfully", updatedUser)))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        if (userService.deleteUser(id)) {
            return ResponseEntity.ok(new ApiResponse<>("User deleted successfully", null));
        }
        return ResponseEntity.notFound().build();
    }
}
