package com.example.stockflow.service;

import com.example.stockflow.dto.DashboardStatsResponse;
import com.example.stockflow.dto.TransactionRequest;
import com.example.stockflow.dto.TransactionResponse;
import com.example.stockflow.entity.InventoryTransaction;
import com.example.stockflow.entity.InventoryTransaction.TransactionType;
import com.example.stockflow.entity.Product;
import com.example.stockflow.exception.BadRequestException;
import com.example.stockflow.exception.ResourceNotFoundException;
import com.example.stockflow.repository.CategoryRepository;
import com.example.stockflow.repository.InventoryTransactionRepository;
import com.example.stockflow.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryTransactionService {

    private final InventoryTransactionRepository transactionRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.getProductId()));

        if (request.getType() == TransactionType.IMPORT) {
            product.setQuantity(product.getQuantity() + request.getQuantity());
        } else if (request.getType() == TransactionType.EXPORT) {
            if (product.getQuantity() < request.getQuantity()) {
                throw new BadRequestException("Insufficient stock quantity for product: " + product.getName());
            }
            product.setQuantity(product.getQuantity() - request.getQuantity());
        }

        InventoryTransaction transaction = InventoryTransaction.builder()
                .product(product)
                .type(request.getType())
                .quantity(request.getQuantity())
                .note(request.getNote())
                .build();

        InventoryTransaction savedTransaction = transactionRepository.save(transaction);
        return mapToResponse(savedTransaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByProduct(Long productId) {
        return transactionRepository.findByProductId(productId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionsPaged(Long productId, TransactionType type, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name())
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<InventoryTransaction> transactionPage = transactionRepository.searchTransactions(productId, type, pageable);

        return transactionPage.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        long totalProducts = productRepository.count();
        long totalCategories = categoryRepository.count();
        long totalImports = transactionRepository.countByType(TransactionType.IMPORT);
        long totalExports = transactionRepository.countByType(TransactionType.EXPORT);

        return DashboardStatsResponse.builder()
                .totalProducts(totalProducts)
                .totalCategories(totalCategories)
                .totalImportTransactions(totalImports)
                .totalExportTransactions(totalExports)
                .build();
    }

    private TransactionResponse mapToResponse(InventoryTransaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .productId(transaction.getProduct().getId())
                .productName(transaction.getProduct().getName())
                .type(transaction.getType())
                .quantity(transaction.getQuantity())
                .note(transaction.getNote())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}