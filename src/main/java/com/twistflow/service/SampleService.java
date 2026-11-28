package com.twistflow.service;

import com.twistflow.model.*;
import java.time.LocalDate;
import java.util.List;

/**
 * KONTRAK layar Sampel & Bahan.
 */
public interface SampleService {

    List<Sample> getSamples();

    Sample addSample(String name, String buyer);

    List<StockItem> getStock();

    /** Menandai bahan sudah dipesan ke supplier. */
    void orderStock(String name);

}
