package com.twistflow.service;

import com.twistflow.model.*;
import java.util.List;

/**
 * KONTRAK layar Sampel & Bahan.
 */
public interface SampleService {

    List<Sample> getSamples();

    Sample addSample(String name, String buyer);

    Sample addSample(String name, String buyer, String note);

    Sample updateSampleRevision(String code, String action, String note, int addDays);

    void deleteSample(String code);

    List<StockItem> getStock();

    StockItem addStockItem(String name, int stock, int minimum, String unit);

    /** Menandai bahan sudah dipesan ke supplier. */
    void orderStock(String name);

    /** Mencatat penerimaan bahan dari supplier dan menambah stok gudang. */
    void receiveStock(String name, int qty);

    /** Mengoreksi jumlah stok fisik dan batas minimum pemesanan ulang. */
    void adjustStock(String name, int stock, int minimum);

    /** Menghapus jenis bahan baku dari daftar stok gudang. */
    void deleteStockItem(String name);
}