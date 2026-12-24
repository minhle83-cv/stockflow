package com.example.stockflow.service;

import com.example.stockflow.dto.StockReceiptRequest;
import com.example.stockflow.dto.StockReceiptResponse;
import com.example.stockflow.dto.StockReceiptResponse.Header;
import com.example.stockflow.dto.StockReceiptResponse.Line;
import com.example.stockflow.entity.*;
import com.example.stockflow.exception.BadRequestException;
import com.example.stockflow.exception.ConflictException;
import com.example.stockflow.exception.ResourceNotFoundException;
import com.example.stockflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockOperationsService {

    private final WarehouseRepository warehouses;
    private final SupplierRepository suppliers;
    private final UserRepository users;
    private final ProductRepository products;
    private final InventoryRepository inventory;
    private final StockInRepository receiptsIn;
    private final StockOutRepository receiptsOut;

    @Transactional
    public StockReceiptResponse receive(StockReceiptRequest request, String username) {
        if (request.supplierId() == null) throw new BadRequestException("Supplier is required for stock-in");
        Supplier supplier = suppliers.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + request.supplierId()));
        if (!supplier.isActive()) throw new ConflictException("Supplier is inactive");
        Warehouse warehouse = warehouse(request.warehouseId());
        User actor = actor(username);
        List<PreparedLine> items = prepare(request.lines(), warehouse, true);
        StockIn receipt = StockIn.builder().code(code("IN")).warehouse(warehouse).supplier(supplier).createdBy(actor)
                .note(request.note()).totalAmount(total(items)).build();
        for (PreparedLine item : items) {
            receipt.getDetails().add(StockInDetail.builder().stockIn(receipt).product(item.product())
                    .quantity(item.quantity()).unitPrice(item.price()).build());
        }
        return inbound(receiptsIn.save(receipt));
    }

    @Transactional
    public StockReceiptResponse dispatch(StockReceiptRequest request, String username) {
        Warehouse warehouse = warehouse(request.warehouseId());
        User actor = actor(username);
        List<PreparedLine> items = prepare(request.lines(), warehouse, false);
        StockOut receipt = StockOut.builder().code(code("OUT")).warehouse(warehouse)
                .createdBy(actor).note(request.note()).recipientName(request.recipientName()).totalAmount(total(items)).build();
        for (PreparedLine item : items) {
            receipt.getDetails().add(StockOutDetail.builder().stockOut(receipt).product(item.product())
                    .quantity(item.quantity()).unitPrice(item.price()).build());
        }
        return outbound(receiptsOut.save(receipt));
    }

    @Transactional(readOnly = true)
    public StockReceiptResponse receipt(TransactionType type, Long id) {
        return type == TransactionType.IMPORT
                ? receiptsIn.findById(id).map(this::inbound).orElseThrow(() -> missingReceipt(id))
                : receiptsOut.findById(id).map(this::outbound).orElseThrow(() -> missingReceipt(id));
    }

    private List<PreparedLine> prepare(List<StockReceiptRequest.Line> lines, Warehouse warehouse, boolean receiving) {
        List<Long> ids = lines.stream().map(StockReceiptRequest.Line::productId).distinct().sorted().toList();
        if (ids.size() != lines.size()) throw new BadRequestException("A product can appear only once per receipt");

        // Lock existing product rows in the same order, even when the inventory row does not exist yet.
        Map<Long, Product> locked = new HashMap<>();
        for (Long id : ids) {
            Product product = products.findForUpdate(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
            if (!product.isActive()) throw new ConflictException("Product is inactive: " + product.getSku());
            locked.put(id, product);
        }

        List<PreparedLine> prepared = new ArrayList<>(lines.size());
        for (StockReceiptRequest.Line line : lines) {
            Product product = locked.get(line.productId());
            BigDecimal price = receiving ? line.unitPrice() : product.getPrice();
            if (price == null) throw new BadRequestException("Unit price is required for stock-in: " + product.getSku());

            Inventory balance = inventory.findForUpdate(product.getId(), warehouse.getId())
                    .orElseGet(() -> Inventory.builder().product(product).warehouse(warehouse).build());
            long updated = (long) balance.getQuantity() + (receiving ? line.quantity() : -line.quantity());
            if (updated < 0) {
                throw new ConflictException("Insufficient stock for " + product.getSku() + " at " + warehouse.getCode());
            }
            if (updated > Integer.MAX_VALUE) throw new ConflictException("Stock quantity exceeds the supported range");
            balance.setQuantity((int) updated);
            if (balance.getId() == null) inventory.save(balance);
            prepared.add(new PreparedLine(product, line.quantity(), price));
        }
        return prepared;
    }

    private Warehouse warehouse(Long id) {
        return warehouses.findById(id).orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + id));
    }

    private User actor(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new org.springframework.security.core.userdetails.UsernameNotFoundException("Account not found"));
    }

    private String code(String prefix) {
        return prefix + "-" + LocalDate.now().toString().replace("-", "") + "-" + UUID.randomUUID();
    }

    private BigDecimal total(List<PreparedLine> lines) {
        return lines.stream().map(line -> line.price().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Line line(Product p, int quantity, BigDecimal price) {
        return new Line(p.getId(), p.getSku(), p.getName(), quantity, price, price.multiply(BigDecimal.valueOf(quantity)));
    }

    private StockReceiptResponse inbound(StockIn h) {
        return new StockReceiptResponse(new Header(h.getId(), h.getCode(), TransactionType.IMPORT,
                h.getWarehouse().getId(), h.getWarehouse().getName(), h.getSupplier().getId(), h.getSupplier().getName(),
                null, h.getCreatedBy().getUsername(), h.getNote(), h.getTotalAmount(), h.getStatus(), h.getCreatedAt()),
                h.getDetails().stream().map(d -> line(d.getProduct(), d.getQuantity(), d.getUnitPrice())).toList());
    }

    private StockReceiptResponse outbound(StockOut h) {
        return new StockReceiptResponse(new Header(h.getId(), h.getCode(), TransactionType.EXPORT,
                h.getWarehouse().getId(), h.getWarehouse().getName(), null, null, h.getRecipientName(),
                h.getCreatedBy().getUsername(), h.getNote(), h.getTotalAmount(), h.getStatus(), h.getCreatedAt()),
                h.getDetails().stream().map(d -> line(d.getProduct(), d.getQuantity(), d.getUnitPrice())).toList());
    }

    private ResourceNotFoundException missingReceipt(Long id) {
        return new ResourceNotFoundException("Stock receipt not found: " + id);
    }

    private record PreparedLine(Product product, int quantity, BigDecimal price) {}
}
