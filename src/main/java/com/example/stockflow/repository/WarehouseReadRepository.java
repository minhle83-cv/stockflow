package com.example.stockflow.repository;

import com.example.stockflow.dto.DashboardResponse;
import com.example.stockflow.dto.DashboardResponse.*;
import com.example.stockflow.dto.InventoryResponse;
import com.example.stockflow.dto.StockReceiptResponse.Header;
import com.example.stockflow.dto.TransactionResponse;
import com.example.stockflow.entity.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class WarehouseReadRepository {

    private static final String RECEIPTS_FROM = """
             FROM stock_receipts r JOIN warehouses w ON w.id=r.warehouse_id
             JOIN users u ON u.id=r.created_by LEFT JOIN suppliers s ON s.id=r.supplier_id
            """;
    private static final String RECEIPT_COLUMNS = "SELECT r.*, w.name warehouse_name, u.username, s.name supplier_name ";
    private static final String PRODUCT_STOCK = """
            SELECT p.id,p.sku,p.name,p.min_stock_level,COALESCE(SUM(i.quantity),0) quantity
            FROM products p LEFT JOIN inventory i ON i.product_id=p.id
            GROUP BY p.id,p.sku,p.name,p.min_stock_level
            """;
    private static final String INVENTORY_STATE = """
            CASE WHEN COALESCE(i.quantity,0)=0 THEN 'OUT_OF_STOCK'
                 WHEN i.quantity<=p.min_stock_level THEN 'LOW_STOCK' ELSE 'IN_STOCK' END
            """;
    private static final Map<String, String> RECEIPT_SORT = Map.of(
            "id", "r.id", "createdAt", "r.created_at", "code", "r.code", "totalAmount", "r.total_amount");
    private static final Map<String, String> MOVEMENT_SORT = Map.of(
            "id", "m.id", "createdAt", "m.created_at", "type", "m.type", "quantity", "m.quantity");
    private static final Map<String, String> INVENTORY_SORT = Map.of(
            "id", "p.id", "sku", "p.sku", "name", "p.name", "quantity", "quantity", "warehouseId", "w.id");

    private final NamedParameterJdbcTemplate jdbc;

    public Page<Header> receipts(TransactionType type, Long warehouse, Long supplier, String search,
            LocalDate from, LocalDate to, Pageable page) {
        String where = """
                WHERE r.type=:type AND (:warehouse IS NULL OR r.warehouse_id=:warehouse)
                  AND (:supplier IS NULL OR r.supplier_id=:supplier)
                  AND (:search IS NULL OR r.code LIKE CONCAT('%',:search,'%'))
                  AND (:fromDate IS NULL OR r.created_at>=:fromDate)
                  AND (:until IS NULL OR r.created_at<:until)
                """;
        var args = new MapSqlParameterSource().addValue("type", type.name()).addValue("warehouse", warehouse)
                .addValue("supplier", supplier).addValue("search", search).addValue("fromDate", from)
                .addValue("until", to == null ? null : to.plusDays(1));
        return page(RECEIPT_COLUMNS, RECEIPTS_FROM + where, args, page, RECEIPT_SORT, "", this::header);
    }

    public Page<TransactionResponse> movements(Long product, Long warehouse, TransactionType type, Pageable page) {
        String from = """
                 FROM stock_movements m JOIN products p ON p.id=m.product_id
                 WHERE (:product IS NULL OR m.product_id=:product)
                   AND (:warehouse IS NULL OR m.warehouse_id=:warehouse)
                   AND (:type IS NULL OR m.type=:type)
                """;
        var args = new MapSqlParameterSource().addValue("product", product).addValue("warehouse", warehouse)
                .addValue("type", type == null ? null : type.name());
        return page("SELECT m.*, p.name product_name ", from, args, page, MOVEMENT_SORT, "", (r,n) ->
                TransactionResponse.builder().id(r.getLong("id")).productId(r.getLong("product_id"))
                        .productName(r.getString("product_name")).warehouseId(r.getLong("warehouse_id"))
                        .receiptId(r.getLong("receipt_id")).code(r.getString("code"))
                        .type(TransactionType.valueOf(r.getString("type"))).quantity(r.getInt("quantity"))
                        .note(r.getString("note")).createdAt(r.getObject("created_at", LocalDateTime.class)).build());
    }

    public Page<InventoryResponse> inventory(Long product, Long warehouse, Long category, String search,
            String status, Pageable page) {
        String from = """
                 FROM products p CROSS JOIN warehouses w
                 LEFT JOIN inventory i ON i.product_id=p.id AND i.warehouse_id=w.id
                 WHERE (:product IS NULL OR p.id=:product) AND (:warehouse IS NULL OR w.id=:warehouse)
                   AND (:category IS NULL OR p.category_id=:category)
                   AND (:search IS NULL OR p.name LIKE CONCAT('%',:search,'%') OR p.sku LIKE CONCAT('%',:search,'%'))
                   AND (:status IS NULL OR (STOCK_STATE_EXPRESSION)=:status)
                """.replace("STOCK_STATE_EXPRESSION", INVENTORY_STATE);
        var args = new MapSqlParameterSource().addValue("product", product).addValue("warehouse", warehouse)
                .addValue("category", category).addValue("search", search).addValue("status", status);
        return page("SELECT p.id product_id,p.sku,p.name,p.category_id,w.id warehouse_id,w.name warehouse_name,"
                + "COALESCE(i.quantity,0) quantity,p.min_stock_level," + INVENTORY_STATE + " stock_status ",
                from, args, page, INVENTORY_SORT, ", w.id", (r,n) ->
                        new InventoryResponse(r.getLong("product_id"), r.getString("sku"), r.getString("name"),
                                r.getLong("category_id"), r.getLong("warehouse_id"), r.getString("warehouse_name"),
                                r.getInt("quantity"), r.getInt("min_stock_level"), r.getString("stock_status")));
    }

    public List<InventoryResponse> productStock(Long id) {
        return jdbc.query("""
                SELECT p.id product_id,p.sku,p.name,p.category_id,w.id warehouse_id,w.name warehouse_name,
                       COALESCE(i.quantity,0) quantity,p.min_stock_level,%s stock_status
                FROM products p CROSS JOIN warehouses w
                LEFT JOIN inventory i ON i.product_id=p.id AND i.warehouse_id=w.id
                WHERE p.id=:id ORDER BY w.id
                """.formatted(INVENTORY_STATE), Map.of("id",id), (r,n) ->
                new InventoryResponse(r.getLong("product_id"),r.getString("sku"),r.getString("name"),
                        r.getLong("category_id"),r.getLong("warehouse_id"),r.getString("warehouse_name"),
                        r.getInt("quantity"),r.getInt("min_stock_level"),r.getString("stock_status")));
    }

    public DashboardResponse dashboard(LocalDate from, LocalDate to, int limit) {
        Kpis kpis = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM products) products, (SELECT COUNT(*) FROM categories) categories,
                       (SELECT COUNT(*) FROM warehouses) warehouses, (SELECT COUNT(*) FROM suppliers) suppliers,
                       (SELECT COALESCE(SUM(i.quantity),0) FROM inventory i) quantity,
                       (SELECT COALESCE(SUM(i.quantity*p.cost_price),0) FROM inventory i JOIN products p ON p.id=i.product_id) value,
                       (SELECT COUNT(*) FROM stock_in) received, (SELECT COUNT(*) FROM stock_out) dispatched,
                       (SELECT COALESCE(SUM(quantity),0) FROM stock_in_details) received_qty,
                       (SELECT COALESCE(SUM(quantity),0) FROM stock_out_details) dispatched_qty
                """, Map.of(), (r,n) -> new Kpis(r.getLong("products"),r.getLong("categories"),r.getLong("warehouses"),
                r.getLong("suppliers"),r.getLong("quantity"),r.getBigDecimal("value"),r.getLong("received"),
                r.getLong("dispatched"),r.getLong("received_qty"),r.getLong("dispatched_qty")));
        List<Daily> daily = jdbc.query("""
                SELECT DATE(created_at) AS activity_date,
                       SUM(CASE WHEN type='IMPORT' THEN quantity ELSE 0 END) received,
                       SUM(CASE WHEN type='EXPORT' THEN quantity ELSE 0 END) dispatched,
                       COUNT(DISTINCT CASE WHEN type='IMPORT' THEN receipt_id END) stock_in,
                       COUNT(DISTINCT CASE WHEN type='EXPORT' THEN receipt_id END) stock_out
                FROM stock_movements WHERE created_at>=:fromDate AND created_at<:until
                GROUP BY DATE(created_at) ORDER BY DATE(created_at)
                """, Map.of("fromDate",from,"until",to.plusDays(1)), (r,n) -> new Daily(
                r.getObject("activity_date",LocalDate.class),r.getLong("received"),r.getLong("dispatched"),
                r.getLong("stock_in"),r.getLong("stock_out")));
        List<WarehouseStock> warehouses = jdbc.query("""
                SELECT w.id, w.name, COALESCE(SUM(i.quantity),0) quantity,
                       COALESCE(SUM(i.quantity*p.cost_price),0) value
                FROM warehouses w LEFT JOIN inventory i ON i.warehouse_id=w.id
                LEFT JOIN products p ON p.id=i.product_id GROUP BY w.id,w.name ORDER BY w.id
                """, Map.of(), (r,n) -> new WarehouseStock(r.getLong("id"),r.getString("name"),
                r.getLong("quantity"),r.getBigDecimal("value")));
        StockCounts counts = jdbc.queryForObject("""
                SELECT COUNT(CASE WHEN quantity>min_stock_level THEN 1 END) in_stock,
                       COUNT(CASE WHEN quantity>0 AND quantity<=min_stock_level THEN 1 END) low_stock,
                       COUNT(CASE WHEN quantity=0 THEN 1 END) out_of_stock
                FROM (%s) totals
                """.formatted(PRODUCT_STOCK), Map.of(), (r,n) ->
                new StockCounts(r.getLong("in_stock"),r.getLong("low_stock"),r.getLong("out_of_stock")));
        List<Header> recent = jdbc.query(RECEIPT_COLUMNS + RECEIPTS_FROM
                + " ORDER BY r.created_at DESC,r.type,r.id DESC LIMIT :limit", Map.of("limit",limit), this::header);
        return new DashboardResponse(kpis,from,to,daily,warehouses,counts,
                stockAlerts("quantity>0 AND quantity<=min_stock_level",limit),stockAlerts("quantity=0",limit),recent);
    }

    private List<ProductStock> stockAlerts(String condition, int limit) {
        return jdbc.query("SELECT * FROM (" + PRODUCT_STOCK + ") totals WHERE " + condition
                + " ORDER BY quantity,id LIMIT :limit", Map.of("limit",limit), (r,n) -> new ProductStock(
                r.getLong("id"),r.getString("sku"),r.getString("name"),r.getLong("quantity"),r.getInt("min_stock_level")));
    }

    private Header header(ResultSet r, int row) throws SQLException {
        return new Header(r.getLong("id"),r.getString("code"),TransactionType.valueOf(r.getString("type")),
                r.getLong("warehouse_id"),r.getString("warehouse_name"),r.getObject("supplier_id",Long.class),
                r.getString("supplier_name"),r.getString("recipient_name"),r.getString("username"),r.getString("note"),
                r.getBigDecimal("total_amount"),r.getString("status"),r.getObject("created_at",LocalDateTime.class));
    }

    private <T> Page<T> page(String columns, String from, MapSqlParameterSource args, Pageable page,
            Map<String, String> allowed, String tieBreaker, RowMapper<T> mapper) {
        String order = page.getSort().stream().map(s -> allowed.get(s.getProperty()) + " " + s.getDirection().name())
                .collect(Collectors.joining(", "));
        long count = jdbc.queryForObject("SELECT COUNT(*) " + from, args, Long.class);
        args.addValue("limit",page.getPageSize()).addValue("offset",page.getOffset());
        List<T> rows = jdbc.query(columns + from + " ORDER BY " + order + tieBreaker + " LIMIT :limit OFFSET :offset", args, mapper);
        return new PageImpl<>(rows,page,count);
    }
}
