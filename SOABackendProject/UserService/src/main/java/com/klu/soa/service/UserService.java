package com.klu.soa.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import com.klu.soa.dto.AuthResponse;
import com.klu.soa.dto.LoginRequest;
import com.klu.soa.dto.RecordOrderRequest;
import com.klu.soa.dto.SignupRequest;
import com.klu.soa.dto.UpdateOrderStatusRequest;
import com.klu.soa.dto.UserProfileResponse;
import com.klu.soa.entity.User;
import com.klu.soa.entity.UserOrder;
import com.klu.soa.repository.UserOrderRepository;
import com.klu.soa.repository.UserRepository;
import com.klu.soa.security.JwtService;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserOrderRepository userOrderRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, UserOrderRepository userOrderRepository,
                       JwtService jwtService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userOrderRepository = userOrderRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getCustomers() {
        return userRepository.findAll().stream()
                .filter(user -> "CUSTOMER".equalsIgnoreCase(user.getRole()))
                .toList();
    }

        public List<UserOrder> getMyOrders(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return userOrderRepository.findByUserIdOrderByOrderDateDesc(user.getId());
        }

        public UserOrder recordOrder(String email, RecordOrderRequest request) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        UserOrder order = new UserOrder();
        order.setUserId(user.getId());
        order.setOrderId(request.orderId());
        order.setMedicineId(request.medicineId());
        order.setQuantity(request.quantity());
        order.setTotalAmount(request.totalAmount());
        order.setExpiryDate(request.expiryDate());
        order.setStatus(UserOrder.OrderStatus.valueOf(request.status()));
        return userOrderRepository.save(order);
        }

        public UserOrder updateMyOrderStatus(String email, Long orderId, UpdateOrderStatusRequest request) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        UserOrder order = userOrderRepository.findByUserIdAndOrderId(user.getId(), orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        order.setStatus(UserOrder.OrderStatus.valueOf(request.status()));
        return userOrderRepository.save(order);
        }

    public UserOrder updateOrderStatusForAdmin(Long orderId, UpdateOrderStatusRequest request) {
        UserOrder order = userOrderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        order.setStatus(UserOrder.OrderStatus.valueOf(request.status()));
        return userOrderRepository.save(order);
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return new UserProfileResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getPhone(), user.getRole());
    }

    public User createUser(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        try {
            return userRepository.save(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
    }

    public AuthResponse signup(SignupRequest request) {
        return createSignupResponse(signupWithRole(request, "CUSTOMER"), "Signup successful");
    }

    public AuthResponse signupDeliveryPartner(SignupRequest request) {
        return createSignupResponse(signupWithRole(request, "DELIVERY_PARTNER"),
                "Delivery partner signup successful");
    }

    private AuthResponse createSignupResponse(User user, String message) {
        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), message, token);
    }

    private User signupWithRole(SignupRequest request, String role) {
        String email = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(email);
        user.setPhone(request.getPhone());
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        return userRepository.save(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        User user = userOpt.get();
        boolean passwordMatches = isEncodedPassword(user.getPassword())
                ? passwordEncoder.matches(request.getPassword(), user.getPassword())
                : request.getPassword().equals(user.getPassword());
        if (!passwordMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (!isEncodedPassword(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userRepository.save(user);
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), "Login successful", token);
    }

    public Optional<User> updateUser(Long id, User userDetails) {
        return userRepository.findById(id).map(existing -> {
            existing.setFullName(userDetails.getFullName());
            existing.setEmail(userDetails.getEmail());
            existing.setPhone(userDetails.getPhone());
            existing.setRole(userDetails.getRole());
            if (userDetails.getPassword() != null && !userDetails.getPassword().isBlank()) {
                existing.setPassword(passwordEncoder.encode(userDetails.getPassword()));
            }
            return userRepository.save(existing);
        });
    }

    private boolean isEncodedPassword(String password) {
        return password != null && password.startsWith("$2");
    }

    public boolean deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            return false;
        }
        userRepository.deleteById(id);
        return true;
    }
}
