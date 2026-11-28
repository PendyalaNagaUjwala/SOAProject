package com.klu.soa.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.klu.soa.entity.Manufacturer;
import com.klu.soa.entity.ManufacturerMedicine;
import com.klu.soa.service.ManufacturerService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/manufacturers")
public class ManufacturerController {
    private final ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    public List<Manufacturer> getAllManufacturers() {
        return manufacturerService.getAllManufacturers();
    }

    @PostMapping
    public ResponseEntity<Manufacturer> createManufacturer(@Valid @RequestBody Manufacturer manufacturer) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(manufacturerService.createManufacturer(manufacturer));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Manufacturer> updateManufacturer(@PathVariable Long id,
                                                           @Valid @RequestBody Manufacturer manufacturer) {
        return manufacturerService.updateManufacturer(id, manufacturer)
            .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteManufacturer(@PathVariable Long id) {
        return manufacturerService.deleteManufacturer(id)
            ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/me")
    public Manufacturer getMyProfile(Authentication authentication) {
        return manufacturerService.getManufacturerByEmail(authentication.getName());
    }

    @GetMapping("/me/medicines")
    public List<ManufacturerMedicine> getMyMedicines(Authentication authentication) {
        Manufacturer manufacturer = manufacturerService.getManufacturerByEmail(authentication.getName());
        return manufacturerService.getMedicines(manufacturer.getId());
    }

    @PostMapping("/me/medicines")
    public ResponseEntity<ManufacturerMedicine> createMyMedicine(
            Authentication authentication, @Valid @RequestBody ManufacturerMedicine medicine) {
        Manufacturer manufacturer = manufacturerService.getManufacturerByEmail(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(manufacturerService.createMedicine(manufacturer.getId(), medicine));
    }

    @PutMapping("/me/medicines/{medicineId}")
    public ResponseEntity<ManufacturerMedicine> updateMyMedicine(
            Authentication authentication, @PathVariable Long medicineId,
            @Valid @RequestBody ManufacturerMedicine medicine) {
        Manufacturer manufacturer = manufacturerService.getManufacturerByEmail(authentication.getName());
        return manufacturerService.updateMedicine(manufacturer.getId(), medicineId, medicine)
            .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/me/medicines/{medicineId}")
    public ResponseEntity<Void> deleteMyMedicine(Authentication authentication,
                                                  @PathVariable Long medicineId) {
        Manufacturer manufacturer = manufacturerService.getManufacturerByEmail(authentication.getName());
        return manufacturerService.deleteMedicine(manufacturer.getId(), medicineId)
            ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/{id}/medicines")
    public List<ManufacturerMedicine> getManufacturerMedicines(@PathVariable Long id) {
        return manufacturerService.getMedicines(id);
    }

    @PostMapping("/{id}/medicines")
    public ResponseEntity<ManufacturerMedicine> createManufacturerMedicine(
            @PathVariable Long id, @Valid @RequestBody ManufacturerMedicine medicine) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(manufacturerService.createMedicine(id, medicine));
    }

    @PutMapping("/{id}/medicines/{medicineId}")
    public ResponseEntity<ManufacturerMedicine> updateManufacturerMedicine(
            @PathVariable Long id, @PathVariable Long medicineId,
            @Valid @RequestBody ManufacturerMedicine medicine) {
        return manufacturerService.updateMedicine(id, medicineId, medicine)
            .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}/medicines/{medicineId}")
    public ResponseEntity<Void> deleteManufacturerMedicine(@PathVariable Long id,
                                                            @PathVariable Long medicineId) {
        return manufacturerService.deleteMedicine(id, medicineId)
            ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
