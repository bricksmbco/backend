package com.brickkiln.management.report.service;

import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.payment.repository.PaymentRepository;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.repository.ProductionBatchRepository;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import com.brickkiln.management.supplier.repository.SupplierRepository;
import com.brickkiln.management.wastage.repository.WastageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final JdbcTemplate jdbcTemplate;
    private final SalesOrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final DispatchRepository dispatchRepository;
    private final ProductionBatchRepository batchRepository;
    private final WastageRepository wastageRepository;
    private final SupplierRepository supplierRepository;

    // ===== DASHBOARD STATS =====

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStats(LocalDate startDate) {
        long todaySales = orderRepository.countCompletedOrders();
        Long dispatchedBricks = dispatchRepository.sumDeliveredQuantity(startDate, LocalDate.now());

        BigDecimal totalCollection = paymentRepository.getTotalIncomingPaymentsSince(startDate);
        BigDecimal totalExpenses = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE expense_date >= ?",
                BigDecimal.class, startDate);

        long activeBatches = batchRepository.countActiveBatches();
        Long wastageQty = wastageRepository.getTotalWastageQuantity(startDate, LocalDate.now());
        BigDecimal wastageCost = wastageRepository.getTotalWastageCost(startDate, LocalDate.now());

        return Map.of(
                "todaySales", todaySales,
                "dispatchedBricks", dispatchedBricks != null ? dispatchedBricks : 0L,
                "totalCollection", totalCollection != null ? totalCollection : BigDecimal.ZERO,
                "totalExpenses", totalExpenses != null ? totalExpenses : BigDecimal.ZERO,
                "activeBatches", activeBatches,
                "wastageQuantity", wastageQty != null ? wastageQty : 0L,
                "wastageCost", wastageCost != null ? wastageCost : BigDecimal.ZERO
        );
    }

    // ===== SALES REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSalesReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT o.order_number, o.order_date, c.name AS customer_name,
                       o.total_amount, o.advance_amount, o.balance_amount, o.status
                FROM sales_orders o
                JOIN customers c ON o.customer_id = c.id
                WHERE o.order_date BETWEEN ? AND ?
                ORDER BY o.order_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalSalesAmount(LocalDate start, LocalDate end) {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM sales_orders WHERE order_date BETWEEN ? AND ?",
                BigDecimal.class, start, end);
    }

    // ===== CUSTOMER LEDGER =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCustomerLedger(Long customerId, LocalDate start, LocalDate end) {
        String sql = """
                SELECT 'SALE' AS type, o.order_number AS ref, o.order_date,
                       o.total_amount AS debit, 0 AS credit
                FROM sales_orders o WHERE o.customer_id = ? AND o.order_date BETWEEN ? AND ?
                UNION ALL
                SELECT 'PAYMENT' AS type, p.payment_number AS ref, p.payment_date,
                       0 AS debit, p.amount AS credit
                FROM payments p WHERE p.customer_id = ? AND p.payment_date BETWEEN ? AND ?
                ORDER BY ref
                """;
        return jdbcTemplate.queryForList(sql, customerId, start, end, customerId, start, end);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCustomerOutstanding(Long customerId) {
        BigDecimal totalSales = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM sales_orders WHERE customer_id = ?",
                BigDecimal.class, customerId);
        BigDecimal totalPaid = paymentRepository.getTotalPaymentsByCustomer(customerId);
        return (totalSales != null ? totalSales : BigDecimal.ZERO)
                .subtract(totalPaid != null ? totalPaid : BigDecimal.ZERO);
    }

    // ===== PAYMENT REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPaymentReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT p.payment_number, p.payment_date, c.name AS customer_name,
                       p.amount, p.payment_mode, p.reference_number, p.status
                FROM payments p
                LEFT JOIN customers c ON p.customer_id = c.id
                WHERE p.payment_date BETWEEN ? AND ?
                ORDER BY p.payment_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalCollection(LocalDate start, LocalDate end) {
        return paymentRepository.getTotalIncomingPaymentsSince(start);
    }

    // ===== INVENTORY REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getInventoryReport() {
        String sql = """
                SELECT p.name AS product_name, p.product_code,
                       COALESCE(SUM(s.quantity_bricks), 0) AS total_quantity,
                       COUNT(DISTINCT s.location_id) AS location_count
                FROM products p
                LEFT JOIN inventory_stock s ON s.product_id = p.id
                GROUP BY p.id, p.name, p.product_code
                ORDER BY p.name
                """;
        return jdbcTemplate.queryForList(sql);
    }

    // ===== PRODUCTION REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getProductionReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT b.batch_number, b.production_date, b.raw_brick_quantity,
                       b.current_stage, b.status, b.total_production_cost
                FROM production_batches b
                WHERE b.production_date BETWEEN ? AND ?
                ORDER BY b.production_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    @Transactional(readOnly = true)
    public long countActiveBatches() {
        return batchRepository.countActiveBatches();
    }

    // ===== COAL REPORTS =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCoalPurchaseReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT cp.purchase_number, cp.purchase_date, cp.truck_number, cp.quantity_tons,
                       cp.purchase_price_per_ton, cp.transportation_cost, cp.loading_cost,
                       cp.total_amount, s.name AS supplier_name
                FROM coal_purchases cp
                LEFT JOIN suppliers s ON cp.supplier_id = s.id
                WHERE cp.purchase_date BETWEEN ? AND ?
                ORDER BY cp.purchase_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCoalConsumptionReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT cc.consumption_date, cc.batch_id, cc.quantity_tons,
                       b.batch_number
                FROM coal_consumptions cc
                LEFT JOIN production_batches b ON cc.batch_id = b.id
                WHERE cc.consumption_date BETWEEN ? AND ?
                ORDER BY cc.consumption_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    // ===== EXPENSE REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getExpenseReport(LocalDate start, LocalDate end, String category) {
        String sql = """
                SELECT e.expense_number, e.expense_date, e.category, e.amount,
                       e.description, s.name AS supplier_name, b.batch_number
                FROM expenses e
                LEFT JOIN suppliers s ON e.supplier_id = s.id
                LEFT JOIN production_batches b ON e.batch_id = b.id
                WHERE e.expense_date BETWEEN ? AND ?
                """;
        List<Object> params = new ArrayList<>();
        params.add(start);
        params.add(end);
        if (category != null && !category.isBlank()) {
            sql += " AND e.category = ?";
            params.add(category);
        }
        sql += " ORDER BY e.expense_date DESC";
        return jdbcTemplate.queryForList(sql, params.toArray());
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalExpenses(LocalDate start, LocalDate end) {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE expense_date BETWEEN ? AND ? AND status = 'ACTIVE'",
                BigDecimal.class, start, end);
    }

    // ===== WASTAGE REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getWastageReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT w.waste_date, w.batch_id, w.quantity_bricks, w.wastage_stage,
                       w.estimated_cost, w.reason
                FROM wastage_transactions w
                WHERE w.waste_date BETWEEN ? AND ?
                ORDER BY w.waste_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalWastageCost(LocalDate start, LocalDate end) {
        return wastageRepository.getTotalWastageCost(start, end);
    }

    // ===== DISPATCH REPORT =====

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getDispatchReport(LocalDate start, LocalDate end) {
        String sql = """
                SELECT d.dispatch_number, d.dispatch_date, d.status, d.driver_name,
                       d.destination, o.order_number, c.name AS customer_name
                FROM dispatches d
                LEFT JOIN sales_orders o ON d.order_id = o.id
                LEFT JOIN customers c ON d.customer_id = c.id
                WHERE d.dispatch_date BETWEEN ? AND ?
                ORDER BY d.dispatch_date DESC
                """;
        return jdbcTemplate.queryForList(sql, start, end);
    }

    // ===== PROFIT REPORT =====

    @Transactional(readOnly = true)
    public Map<String, Object> getProfitReport(LocalDate start, LocalDate end) {
        BigDecimal revenue = getTotalSalesAmount(start, end);
        BigDecimal collection = getTotalCollection(start, end);
        BigDecimal expenses = getTotalExpenses(start, end);
        BigDecimal wastageLoss = getTotalWastageCost(start, end);

        BigDecimal profit = revenue.subtract(expenses).subtract(wastageLoss);

        return Map.of(
                "revenue", revenue != null ? revenue : BigDecimal.ZERO,
                "collection", collection != null ? collection : BigDecimal.ZERO,
                "expenses", expenses != null ? expenses : BigDecimal.ZERO,
                "wastageLoss", wastageLoss != null ? wastageLoss : BigDecimal.ZERO,
                "profit", profit
        );
    }

    // ===== SUPPLIER LEDGER =====

    @Transactional(readOnly = true)
    public BigDecimal getSupplierOutstanding(Long supplierId) {
        var supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", supplierId));
        return supplier.getOpeningBalance();
    }
}
