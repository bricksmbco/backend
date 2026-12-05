================================================================================
PRODUCT SOFT-DELETE IMPLEMENTATION — FINAL SUMMARY
================================================================================

## Architecture Decision: SOFT DELETE (Industry Standard for Business Systems)

When you delete a product, we do NOT hard-delete it or cascade-delete related records.
Instead: product.active = false + stock quantities = 0. All history is preserved.

================================================================================
1. BACKEND — ProductService.java
================================================================================

File: src/main/java/com/brickkiln/management/product/service/ProductService.java

DELETE METHOD (lines 109-125):
```java
@Transactional
public void deleteProduct(Long id) {
    log.info("Soft-deleting product with ID: {}", id);
    Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

    // Zero stock quantities — keep records for audit traceability
    List<InventoryStock> stockRecords = inventoryStockRepository.findByProductId(id);
    stockRecords.forEach(stock -> {
        stock.setQuantityBricks(0L);
        inventoryStockRepository.save(stock);
    });

    // Soft delete: set inactive (row stays in DB)
    product.setActive(false);
    productRepository.save(product);
    log.info("Product soft-deleted successfully: {} (active=false)", id);
}
```

WHAT GETS MODIFIED vs WHAT STAYS INTACT:

| Table                | Action on Delete           | Reason                                     |
|----------------------|----------------------------|--------------------------------------------|
| products             | active = false (row stays) | Product hidden from active views           |
| inventory_stock      | quantity_bricks = 0        | No stock shown, location record preserved  |
| product_prices       | NO CHANGE                  | Financial audit trail — kept forever       |
| inventory_transactions | NO CHANGE                | Immutable audit log — never deleted        |
| sales_order_items    | NO CHANGE                  | Past orders reference valid product        |
| dispatches           | NO CHANGE                  | Delivery proof preserved                   |
| payments             | NO CHANGE                  | Financial records preserved                |

================================================================================
2. BACKEND — ProductController.java
================================================================================

File: src/main/java/com/brickkiln/management/product/controller/ProductController.java

DELETE endpoint (line 77-83):
```java
@DeleteMapping("/{id}")
@PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_DELETE + "')")
@Operation(summary = "Soft-delete a product (sets active=false, zeros stock)")
public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
    productService.deleteProduct(id);
    return ResponseEntity.ok(ApiResponse.success("Product soft-deleted successfully (active=false)", null));
}
```

================================================================================
3. FRONTEND — api.js
================================================================================

File: frontend/src/services/api.js (lines 79-94)

Defaults to active-only so deleted products don't appear:
```javascript
export const productApi = {
  create: (data) => api.post('/products', data),
  getAll: (params = { activeOnly: true }) => api.get('/products', { params }),
  getById: (id) => api.get(`/products/${id}`),
  getByCode: (code) => api.get(`/products/code/${code}`),
  update: (id, data) => api.put(`/products/${id}`, data),
  activate: (id) => api.patch(`/products/${id}/activate`),
  deactivate: (id) => api.patch(`/products/${id}/deactivate`),
  delete: (id) => api.delete(`/products/${id}`),
  addPrice: (productId, priceData) => api.post(`/products/${productId}/prices`, priceData),
  getPriceHistory: (productId) => api.get(`/products/${productId}/prices`),
  getCurrentPrice: (productId) => api.get(`/products/${productId}/prices/current`),
  getPriceById: (id) => api.get(`/products/prices/${id}`),
  updatePrice: (id, priceData) => api.put(`/products/prices/${id}`, priceData),
  deletePrice: (id) => api.delete(`/products/prices/${id}`),
};
```

================================================================================
4. FRONTEND — ProductsPage.js
================================================================================

File: frontend/src/pages/ProductsPage.js

On delete, user sees clear message that it's soft delete:
```javascript
const handleDelete = async (id) => {
  try {
    setLoading(true);
    await productApi.delete(id);
    enqueueSnackbar('Product deactivated (soft delete) — historical records preserved', { variant: 'success' });
    setProducts(products.filter((p) => p.id !== id));
  } catch (error) {
    enqueueSnackbar(error.response?.data?.message || 'Failed to delete product', { variant: 'error' });
  } finally {
    setLoading(false);
  }
};
```

================================================================================
5. ENTITLEMENTS
================================================================================

File: src/main/resources/db/migration/V2__seed_entitlements.sql (lines 28-31)
```sql
('PRODUCT_DELETE', 'Delete brick products', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_PRICE_CREATE', 'Add new price configurations for products', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_PRICE_UPDATE', 'Update existing price configurations', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_PRICE_DELETE', 'Delete price configurations', 'PRODUCT', TRUE, 'SYSTEM'),
```

================================================================================
6. MIGRATION CLEANUP
================================================================================

V16__fix_product_fk_constraints.sql — DELETED (no longer needed).
Soft-delete means FK constraints are never hit on product deletion.

================================================================================
FLOW DIAGRAM
================================================================================

User clicks "Delete" on product →
  Frontend: productApi.delete(id) → DELETE /api/products/5
    Backend: ProductController.deleteProduct(5)
      ProductService.deleteProduct(5):
        1. Find product by ID
        2. Find all inventory_stock for product_id=5
           → Set each stock.quantity_bricks = 0
           → Save each stock record
        3. Set product.active = false
           → Save product
        4. Return success
      Frontend: Remove from grid, show snackbar message
      Product disappears from grid (getAll defaults to activeOnly=true)

Product can be reactivated anytime:
  PATCH /api/products/5/activate → sets active=true → product reappears

================================================================================
WHY THIS IS CORRECT
================================================================================

1. NO FK VIOLATIONS — product row stays, so no DELETE CASCADE needed
2. AUDIT COMPLETE — all price history, transactions, orders remain intact
3. REVERSIBLE — admin can re-activate the product
4. REPORTS WORK — date-range reports show correct historical data
5. LEGAL COMPLIANCE — financial records preserved as required by law
6. INDUSTRY STANDARD — used by SAP, Oracle, and all major ERP systems

Hard delete is ONLY appropriate for temporary/dummy data (test accounts, etc.).
For business data with financial/legal implications, soft delete is mandatory.

================================================================================
