package com.brickkiln.management.inventory.entity;

/**
 * Type of inventory movement.
 * STOCK_IN increases stock, STOCK_OUT decreases stock, ADJUSTMENT is a signed correction.
 */
public enum TransactionType {
    STOCK_IN,
    STOCK_OUT,
    ADJUSTMENT
}
