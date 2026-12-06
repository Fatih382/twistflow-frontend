package com.twistflow.service.api;

import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.twistflow.model.Craftsman;
import com.twistflow.model.QcRecord;
import com.twistflow.model.Slip;
import com.twistflow.service.QcService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class ApiQcService implements QcService {

    private static final Type QC_LIST = new TypeToken<List<QcRecord>>() {}.getType();
    private static final Type SLIP_LIST = new TypeToken<List<Slip>>() {}.getType();
    private static final Type CRAFTSMAN_LIST = new TypeToken<List<Craftsman>>() {}.getType();

    @Override
    public String getOrderLabel() {
        String json = ApiClient.get("/api/qc/config");
        return JsonParser.parseString(json).getAsJsonObject().get("orderLabel").getAsString();
    }

    @Override
    public double getRejectLimitPercent() {
        String json = ApiClient.get("/api/qc/config");
        return JsonParser.parseString(json).getAsJsonObject().get("rejectLimitPercent").getAsDouble();
    }

    @Override
    public String getPeriodLabel() {
        String json = ApiClient.get("/api/qc/config");
        return JsonParser.parseString(json).getAsJsonObject().get("periodLabel").getAsString();
    }

    @Override
    public List<QcRecord> getRecords() {
        String json = ApiClient.get("/api/qc");
        return ApiClient.gson().fromJson(json, QC_LIST);
    }

    @Override
    public List<Craftsman> getAvailableCraftsmen() {
        String json = ApiClient.get("/api/craftsmen");
        return ApiClient.gson().fromJson(json, CRAFTSMAN_LIST);
    }

    @Override
    public void inputQc(String craftsmanId, int checked, int rejected, String cause) {
        Map<String, Object> body = Map.of(
                "craftsmanId", craftsmanId,
                "checked", checked,
                "rejected", rejected,
                "cause", cause != null ? cause : ""
        );
        ApiClient.post("/api/qc", body);
    }

    @Override
    public void updateQc(String craftsmanId, int checked, int rejected, String cause, boolean paid) {
        Map<String, Object> body = Map.of(
                "checked", checked,
                "rejected", rejected,
                "cause", cause != null ? cause : "",
                "paid", paid
        );
        ApiClient.put("/api/qc/" + encode(craftsmanId), body);
    }

    @Override
    public void deleteQc(String craftsmanId) {
        ApiClient.delete("/api/qc/" + encode(craftsmanId));
    }

    @Override
    public Slip buildSlip(String craftsmanId) {
        String json = ApiClient.get("/api/qc/slips/" + encode(craftsmanId));
        return ApiClient.gson().fromJson(json, Slip.class);
    }

    @Override
    public List<Slip> buildAllSlips() {
        String json = ApiClient.get("/api/qc/slips");
        return ApiClient.gson().fromJson(json, SLIP_LIST);
    }

    @Override
    public void markPaid(String craftsmanId) {
        ApiClient.put("/api/qc/" + encode(craftsmanId) + "/pay", null);
    }

    private String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}