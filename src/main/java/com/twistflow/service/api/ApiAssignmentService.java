package com.twistflow.service.api;

import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.twistflow.model.AssignmentJob;
import com.twistflow.model.OrderDetail;
import com.twistflow.model.PlanLine;
import com.twistflow.model.Recommendation;
import com.twistflow.service.AssignmentService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApiAssignmentService implements AssignmentService {

    private static final Type JOB_LIST = new TypeToken<List<AssignmentJob>>() {}.getType();
    private static final Type ORDER_LIST = new TypeToken<List<OrderDetail>>() {}.getType();
    private static final Type REC_LIST = new TypeToken<List<Recommendation>>() {}.getType();
    private static final Type PLAN_LIST = new TypeToken<List<PlanLine>>() {}.getType();

    @Override
    public List<AssignmentJob> getAllJobs() {
        String json = ApiClient.get("/api/assignments/jobs");
        return ApiClient.gson().fromJson(json, JOB_LIST);
    }

    @Override
    public AssignmentJob getJob() {
        return getJob(null);
    }

    @Override
    public AssignmentJob getJob(String orderCode) {
        String query = (orderCode != null && !orderCode.isBlank()) ? "?orderCode=" + encode(orderCode) : "";
        String json = ApiClient.get("/api/assignments/job" + query);
        return ApiClient.gson().fromJson(json, AssignmentJob.class);
    }

    @Override
    public AssignmentJob saveJob(AssignmentJob job) {
        String json = ApiClient.post("/api/assignments/jobs", job);
        return ApiClient.gson().fromJson(json, AssignmentJob.class);
    }

    @Override
    public void deleteJob(String orderCode) {
        ApiClient.delete("/api/assignments/jobs/" + encode(orderCode));
    }

    @Override
    public List<OrderDetail> getAvailableOrders() {
        String json = ApiClient.get("/api/orders");
        return ApiClient.gson().fromJson(json, ORDER_LIST);
    }

    @Override
    public List<Recommendation> recommend() {
        return recommend(null);
    }

    @Override
    public List<Recommendation> recommend(String orderCode) {
        String query = (orderCode != null && !orderCode.isBlank()) ? "?orderCode=" + encode(orderCode) : "";
        String json = ApiClient.get("/api/assignments/recommendations" + query);
        return ApiClient.gson().fromJson(json, REC_LIST);
    }

    @Override
    public List<PlanLine> buildPlan(int totalPcs, List<String> selectedIds) {
        return buildPlan(null, totalPcs, selectedIds);
    }

    @Override
    public List<PlanLine> buildPlan(String orderCode, int totalPcs, List<String> selectedIds) {
        Map<String, Object> body = new HashMap<>();
        body.put("orderCode", orderCode);
        body.put("totalPcs", totalPcs);
        body.put("selectedIds", selectedIds);
        String json = ApiClient.post("/api/assignments/plan", body);
        return ApiClient.gson().fromJson(json, PLAN_LIST);
    }

    @Override
    public int getCurrentEstimateDay() {
        return getCurrentEstimateDay(null);
    }

    @Override
    public int getCurrentEstimateDay(String orderCode) {
        String query = (orderCode != null && !orderCode.isBlank()) ? "?orderCode=" + encode(orderCode) : "";
        String json = ApiClient.get("/api/assignments/estimate" + query);
        return JsonParser.parseString(json).getAsJsonObject().get("currentEstimateDay").getAsInt();
    }

    @Override
    public int getTargetDay() {
        return getTargetDay(null);
    }

    @Override
    public int getTargetDay(String orderCode) {
        String query = (orderCode != null && !orderCode.isBlank()) ? "?orderCode=" + encode(orderCode) : "";
        String json = ApiClient.get("/api/assignments/estimate" + query);
        return JsonParser.parseString(json).getAsJsonObject().get("targetDay").getAsInt();
    }

    @Override
    public int projectEstimateDay(int plannedPcs) {
        return projectEstimateDay(null, plannedPcs);
    }

    @Override
    public int projectEstimateDay(String orderCode, int plannedPcs) {
        StringBuilder sb = new StringBuilder("/api/assignments/project-estimate?plannedPcs=").append(plannedPcs);
        if (orderCode != null && !orderCode.isBlank()) {
            sb.append("&orderCode=").append(encode(orderCode));
        }
        String json = ApiClient.get(sb.toString());
        return JsonParser.parseString(json).getAsJsonObject().get("projectedEstimateDay").getAsInt();
    }

    @Override
    public void confirm(List<PlanLine> plan) {
        confirm(null, plan);
    }

    @Override
    public void confirm(String orderCode, List<PlanLine> plan) {
        Map<String, Object> body = new HashMap<>();
        body.put("orderCode", orderCode);
        body.put("plan", plan);
        ApiClient.post("/api/assignments/confirm", body);
    }

    private String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}