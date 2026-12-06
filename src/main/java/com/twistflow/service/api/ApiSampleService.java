package com.twistflow.service.api;

import com.google.gson.reflect.TypeToken;
import com.twistflow.model.Sample;
import com.twistflow.model.StockItem;
import com.twistflow.service.SampleService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class ApiSampleService implements SampleService {

    private static final Type SAMPLE_LIST = new TypeToken<List<Sample>>() {}.getType();
    private static final Type STOCK_LIST = new TypeToken<List<StockItem>>() {}.getType();

    @Override
    public List<Sample> getSamples() {
        String json = ApiClient.get("/api/samples");
        return ApiClient.gson().fromJson(json, SAMPLE_LIST);
    }

    @Override
    public Sample addSample(String name, String buyer) {
        return addSample(name, buyer, "");
    }

    @Override
    public Sample addSample(String name, String buyer, String note) {
        Map<String, Object> body = Map.of(
                "name", name,
                "buyer", buyer,
                "note", note != null ? note : "");
        String json = ApiClient.post("/api/samples", body);
        return ApiClient.gson().fromJson(json, Sample.class);
    }

    @Override
    public Sample updateSampleRevision(String code, String action, String note, int addDays) {
        Map<String, Object> body = Map.of(
                "action", action,
                "note", note != null ? note : "",
                "addDays", addDays);
        String json = ApiClient.put("/api/samples/" + code + "/revisions", body);
        return ApiClient.gson().fromJson(json, Sample.class);
    }

    @Override
    public void deleteSample(String code) {
        ApiClient.delete("/api/samples/" + code);
    }

    @Override
    public List<StockItem> getStock() {
        String json = ApiClient.get("/api/samples/stock");
        return ApiClient.gson().fromJson(json, STOCK_LIST);
    }

    @Override
    public StockItem addStockItem(String name, int stock, int minimum, String unit) {
        Map<String, Object> body = Map.of(
                "name", name,
                "stock", stock,
                "minimum", minimum,
                "unit", unit != null ? unit : "m");
        String json = ApiClient.post("/api/samples/stock", body);
        return ApiClient.gson().fromJson(json, StockItem.class);
    }

    @Override
    public void orderStock(String name) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiClient.put("/api/samples/stock/order?name=" + encoded, null);
    }

    @Override
    public void receiveStock(String name, int qty) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiClient.put("/api/samples/stock/receive?name=" + encoded + "&qty=" + qty, null);
    }

    @Override
    public void adjustStock(String name, int stock, int minimum) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiClient.put("/api/samples/stock/adjust?name=" + encoded + "&stock=" + stock + "&minimum=" + minimum, null);
    }

    @Override
    public void deleteStockItem(String name) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiClient.delete("/api/samples/stock?name=" + encoded);
    }
}   