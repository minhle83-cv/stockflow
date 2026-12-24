package com.example.stockflow.repository;

import com.example.stockflow.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    @Query("""
            select s from Supplier s where (:active is null or s.active = :active)
              and (:search is null or lower(s.name) like lower(concat('%', :search, '%'))
                   or lower(s.email) like lower(concat('%', :search, '%'))
                   or lower(s.contactName) like lower(concat('%', :search, '%')))
            """)
    Page<Supplier> search(String search, Boolean active, Pageable pageable);
}
