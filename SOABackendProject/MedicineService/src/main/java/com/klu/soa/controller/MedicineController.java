package com.klu.soa.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;

import com.klu.soa.dto.StockReservationRequest;
import com.klu.soa.dto.StockReservationResponse;
import com.klu.soa.dto.ApiResponse;
import com.klu.soa.entity.Medicine;
import com.klu.soa.service.MedicineService;
import com.klu.soa.security.InternalServiceAuth;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {

    private final MedicineService medicineService;
    private final InternalServiceAuth internalServiceAuth;

    public MedicineController(MedicineService medicineService, InternalServiceAuth internalServiceAuth) {
        this.medicineService = medicineService;
        this.internalServiceAuth = internalServiceAuth;
    }

    @GetMapping
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer or admin JWT token: Bearer <token>", required = true, schema = @Schema(type = "string"))
    public List<Medicine> getAllMedicines() {
        return medicineService.getAllMedicines();
    }

    @GetMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer or admin JWT token: Bearer <token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<Medicine> getMedicineById(@PathVariable Long id) {
        return medicineService.getMedicineById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Medicine>> createMedicine(@Valid @RequestBody Medicine medicine) {
        return new ResponseEntity<>(new ApiResponse<>("Medicine added successfully",
                medicineService.createMedicine(medicine)), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Medicine>> updateMedicine(@PathVariable Long id, @Valid @RequestBody Medicine medicine) {
        return medicineService.updateMedicine(id, medicine)
                .map(updatedMedicine -> ResponseEntity.ok(new ApiResponse<>(
                        "Medicine updated successfully", updatedMedicine)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/reserve")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer JWT token: Bearer <customer-token>", required = true, schema = @Schema(type = "string"))
    @Parameter(name = "X-Internal-Token", in = ParameterIn.HEADER, description = "Trusted OrderService token", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<StockReservationResponse>> reserveStock(
            @PathVariable Long id, @Valid @RequestBody StockReservationRequest request,
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken) {
        internalServiceAuth.requireValid(internalToken);
        return ResponseEntity.ok(new ApiResponse<>("Medicine stock reserved successfully",
                medicineService.reserveStock(id, request)));
    }

    @PostMapping("/{id}/release")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Customer or admin JWT token: Bearer <token>", required = true, schema = @Schema(type = "string"))
    @Parameter(name = "X-Internal-Token", in = ParameterIn.HEADER, description = "Trusted OrderService token", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<StockReservationResponse>> releaseStock(
            @PathVariable Long id, @Valid @RequestBody StockReservationRequest request,
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken) {
        internalServiceAuth.requireValid(internalToken);
        return ResponseEntity.ok(new ApiResponse<>("Medicine stock released successfully",
                medicineService.releaseStock(id, request)));
    }

    @DeleteMapping("/{id}")
    @Parameter(name = "Authorization", in = ParameterIn.HEADER, description = "Admin JWT token: Bearer <admin-token>", required = true, schema = @Schema(type = "string"))
    public ResponseEntity<ApiResponse<Void>> deleteMedicine(@PathVariable Long id) {
        if (medicineService.deleteMedicine(id)) {
            return ResponseEntity.ok(new ApiResponse<>("Medicine deleted successfully", null));
        }
        return ResponseEntity.notFound().build();
    }
}
