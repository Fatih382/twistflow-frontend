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
        Map<String, Object> body = Map.of("name", name, "buyer", buyer);
        String json = ApiClient.post("/api/samples", body);
        return ApiClient.gson().fromJson(json, Sample.class);
    }

    @Override
    public List<StockItem> getStock() {
        String json = ApiClient.get("/api/samples/stock");
        return ApiClient.gson().fromJson(json, STOCK_LIST);
    }

    @Override
    public void orderStock(String name) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        ApiClient.put("/api/samples/stock/order?name=" + encoded, null);
    }
}