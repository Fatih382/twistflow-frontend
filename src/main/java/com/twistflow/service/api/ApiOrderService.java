package com.twistflow.service.api;

import com.google.gson.reflect.TypeToken;
import com.twistflow.model.OrderDetail;
import com.twistflow.service.OrderService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApiOrderService implements OrderService {

    private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();

    @Override
    public LocalDate getToday() {
        String json = ApiClient.get("/api/orders/today");
        return ApiClient.gson().fromJson(json, LocalDate.class);
    }

    @Override
    public List<String> getOrderCodes() {
        String json = ApiClient.get("/api/orders/codes");
        return ApiClient.gson().fromJson(json, STRING_LIST);
    }

    @Override
    public OrderDetail getDetail(String code) {
        String json = ApiClient.get("/api/orders/" + encode(code));
        return ApiClient.gson().fromJson(json, OrderDetail.class);
    }

    @Override
    public OrderDetail updateStageProgress(String code, String stageName, int percent) {
        Map<String, Object> body = Map.of(
                "stageName", stageName,
                "percent", percent
        );
        String json = ApiClient.put("/api/orders/" + encode(code) + "/stages", body);
        return ApiClient.gson().fromJson(json, OrderDetail.class);
    }

    @Override
    public OrderDetail createOrder(String product, String buyer, int qty, LocalDate startDate) {
        Map<String, Object> body = new HashMap<>();
        body.put("product", product);
        body.put("buyer", buyer);
        body.put("qty", qty);
        body.put("startDate", startDate);
        String json = ApiClient.post("/api/orders", body);
        return ApiClient.gson().fromJson(json, OrderDetail.class);
    }

    private String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}