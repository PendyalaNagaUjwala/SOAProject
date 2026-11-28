package com.klu.soa.service;

import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.klu.soa.entity.Manufacturer;
import com.klu.soa.entity.ManufacturerMedicine;
import com.klu.soa.repository.ManufacturerMedicineRepository;
import com.klu.soa.repository.ManufacturerRepository;

@Service
public class ManufacturerService {
    private final ManufacturerRepository manufacturerRepository;
    private final ManufacturerMedicineRepository medicineRepository;

    public ManufacturerService(ManufacturerRepository manufacturerRepository,
                               ManufacturerMedicineRepository medicineRepository) {
        this.manufacturerRepository = manufacturerRepository;
        this.medicineRepository = medicineRepository;
    }

    public List<Manufacturer> getAllManufacturers() {
        return manufacturerRepository.findAll();
    }

    public Optional<Manufacturer> getManufacturer(Long id) {
        return manufacturerRepository.findById(id);
    }

    public Manufacturer getManufacturerByEmail(String email) {
        return manufacturerRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manufacturer not found"));
    }

    public Manufacturer createManufacturer(Manufacturer manufacturer) {
        manufacturer.setEmail(manufacturer.getEmail().trim().toLowerCase());
        return manufacturerRepository.save(manufacturer);
    }

    public Optional<Manufacturer> updateManufacturer(Long id, Manufacturer details) {
        return manufacturerRepository.findById(id).map(existing -> {
            existing.setCompanyName(details.getCompanyName());
            existing.setEmail(details.getEmail().trim().toLowerCase());
            existing.setPhone(details.getPhone());
            existing.setAddress(details.getAddress());
            existing.setLicenseNumber(details.getLicenseNumber());
            existing.setStatus(details.getStatus());
            return manufacturerRepository.save(existing);
        });
    }

    public boolean deleteManufacturer(Long id) {
        if (!manufacturerRepository.existsById(id)) return false;
        manufacturerRepository.deleteById(id);
        return true;
    }

    public List<ManufacturerMedicine> getMedicines(Long manufacturerId) {
        if (!manufacturerRepository.existsById(manufacturerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Manufacturer not found");
        }
        return medicineRepository.findByManufacturerId(manufacturerId);
    }

    public ManufacturerMedicine createMedicine(Long manufacturerId, ManufacturerMedicine medicine) {
        Manufacturer manufacturer = manufacturerRepository.findById(manufacturerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manufacturer not found"));
        medicine.setManufacturer(manufacturer);
        return medicineRepository.save(medicine);
    }

    public Optional<ManufacturerMedicine> updateMedicine(Long manufacturerId, Long medicineId,
                                                         ManufacturerMedicine details) {
        return medicineRepository.findById(medicineId).filter(m ->
            m.getManufacturer().getId().equals(manufacturerId)).map(existing -> {
                existing.setName(details.getName());
                existing.setGenericName(details.getGenericName());
                existing.setCategory(details.getCategory());
                existing.setPrice(details.getPrice());
                existing.setStockQuantity(details.getStockQuantity());
                existing.setExpiryDate(details.getExpiryDate());
                return medicineRepository.save(existing);
            });
    }

    public boolean deleteMedicine(Long manufacturerId, Long medicineId) {
        Optional<ManufacturerMedicine> medicine = medicineRepository.findById(medicineId)
            .filter(m -> m.getManufacturer().getId().equals(manufacturerId));
        if (medicine.isEmpty()) return false;
        medicineRepository.delete(medicine.get());
        return true;
    }
}
