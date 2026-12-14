-- ==============================================================================
-- Flyway Migration V23: Re-initialize coal_stock singleton after V21 truncation
-- ==============================================================================
-- V21 truncated coal_stock but its re-insert ran in the same transaction which
-- may not have persisted on some runs. This migration ensures the singleton row
-- (id=1) exists, as CoalStockService.getCoalStock() expects it.
-- ==============================================================================

INSERT INTO coal_stock (id, opening_stock_tons, total_purchased_tons, total_consumed_tons, closing_stock_tons)
VALUES (1, 0, 0, 0, 0)
ON CONFLICT (id) DO UPDATE SET
    opening_stock_tons = 0,
    total_purchased_tons = 0,
    total_consumed_tons = 0,
    closing_stock_tons = 0;