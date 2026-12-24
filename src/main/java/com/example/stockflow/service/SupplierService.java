package com.example.stockflow.service;

import com.example.stockflow.dto.SupplierDTO;
import com.example.stockflow.entity.Supplier;
import com.example.stockflow.exception.ConflictException;
import com.example.stockflow.exception.ResourceNotFoundException;
import com.example.stockflow.repository.StockInRepository;
import com.example.stockflow.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository suppliers;
    private final StockInRepository receipts;

    public Page<SupplierDTO> list(String search, Boolean active, int page, int size, String sortBy, String sortDir) {
        return suppliers.search(search, active, PageQuery.of(page, size, sortBy, sortDir,
                Set.of("id", "name", "createdAt", "active"))).map(this::response);
    }

    public SupplierDTO detail(Long id) {
        return response(find(id));
    }

    @Transactional
    public SupplierDTO save(Long id, SupplierDTO dto) {
        Supplier supplier = id == null ? Supplier.builder().build() : find(id);
        supplier.setName(dto.name().trim());
        supplier.setEmail(dto.email());
        supplier.setContactName(dto.contactName());
        supplier.setPhone(dto.phone());
        supplier.setAddress(dto.address());
        if (dto.active() != null) supplier.setActive(dto.active());
        return response(suppliers.save(supplier));
    }

    @Transactional
    public void delete(Long id) {
        Supplier supplier = find(id);
        if (receipts.existsBySupplierId(id)) {
            throw new ConflictException("Supplier has receiving history. Deactivate it instead.");
        }
        suppliers.delete(supplier);
    }

    private Supplier find(Long id) {
        return suppliers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + id));
    }

    private SupplierDTO response(Supplier s) {
        return new SupplierDTO(s.getId(), s.getName(), s.getContactName(), s.getEmail(), s.getPhone(), s.getAddress(), s.isActive());
    }
}
