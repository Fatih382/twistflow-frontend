package com.twistflow.service.api;

import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.twistflow.model.MaterialLedger;
import com.twistflow.service.DistributionService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class ApiDistributionService implements DistributionService {

    private static final Type LEDGER_LIST = new TypeToken<List<MaterialLedger>>() {}.getType();

    @Override
    public String getOrderLabel() {
        String json = ApiClient.get("/api/distributions/config");
        return JsonParser.parseString(json).getAsJsonObject().get("orderLabel").getAsString();
    }

    @Override
    public double getRopePerPcs() {
        String json = ApiClient.get("/api/distributions/config");
        return JsonParser.parseString(json).getAsJsonObject().get("ropePerPcs").getAsDouble();
    }

    @Override
    public int getTargetPcs() {
        String json = ApiClient.get("/api/distributions/config");
        return JsonParser.parseString(json).getAsJsonObject().get("targetPcs").getAsInt();
    }

    @Override
    public double getTolerancePercent() {
        String json = ApiClient.get("/api/distributions/config");
        return JsonParser.parseString(json).getAsJsonObject().get("tolerancePercent").getAsDouble();
    }

    @Override
    public List<MaterialLedger> getLedger() {
        String json = ApiClient.get("/api/distributions");
        return ApiClient.gson().fromJson(json, LEDGER_LIST);
    }

    @Override
    public void addMaterialOut(String craftsmanId, double meters) {
        ApiClient.post("/api/distributions/" + encode(craftsmanId) + "/out", Map.of("meters", meters));
    }

    @Override
    public void addDeposit(String craftsmanId, int pcs, double backMeters) {
        ApiClient.post("/api/distributions/" + encode(craftsmanId) + "/deposit",
                Map.of("pcs", pcs, "backMeters", backMeters));
    }

    @Override
    public void updateLedger(String craftsmanId, double outMeters, int pcs, double backMeters, boolean cleared) {
        ApiClient.put("/api/distributions/" + encode(craftsmanId),
                Map.of("out", outMeters, "pcs", pcs, "back", backMeters, "cleared", cleared));
    }

    @Override
    public void deleteLedger(String craftsmanId) {
        ApiClient.delete("/api/distributions/" + encode(craftsmanId));
    }

    @Override
    public void markFair(String craftsmanId) {
        ApiClient.put("/api/distributions/" + encode(craftsmanId) + "/mark-fair", null);
    }

    @Override
    public void saveNote(String craftsmanId, String note) {
        ApiClient.put("/api/distributions/" + encode(craftsmanId) + "/note",
                Map.of("note", note != null ? note : ""));
    }

    private String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}