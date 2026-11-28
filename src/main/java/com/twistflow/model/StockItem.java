package com.twistflow.model;

/** Stok bahan baku di gudang Bogor. */
public record StockItem(String name, double stock, double minimum, String unit, boolean ordered) {
}
