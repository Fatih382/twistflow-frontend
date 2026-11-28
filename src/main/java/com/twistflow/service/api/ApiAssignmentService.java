package com.twistflow.service.api;

import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.twistflow.model.AssignmentJob;
import com.twistflow.model.PlanLine;
import com.twistflow.model.Recommendation;
import com.twistflow.service.AssignmentService;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class ApiAssignmentService implements AssignmentService {

    private static final Type REC_LIST = new TypeToken<List<Recommendation>>() {}.getType();
    private static final Type PLAN_LIST = new TypeToken<List<PlanLine>>() {}.getType();

    @Override
    public AssignmentJob getJob() {
        String json = ApiClient.get("/api/assignments/job");
        return ApiClient.gson().fromJson(json, AssignmentJob.class);
    }

    @Override
    public List<Recommendation> recommend() {
        String json = ApiClient.get("/api/assignments/recommendations");
        return ApiClient.gson().fromJson(json, REC_LIST);
    }

    @Override
    public List<PlanLine> buildPlan(int totalPcs, List<String> selectedIds) {
        Map<String, Object> body = Map.of(
                "totalPcs", totalPcs,
                "selectedIds", selectedIds
        );
        String json = ApiClient.post("/api/assignments/plan", body);
        return ApiClient.gson().fromJson(json, PLAN_LIST);
    }

    @Override
    public int getCurrentEstimateDay() {
        String json = ApiClient.get("/api/assignments/estimate");
        return JsonParser.parseString(json).getAsJsonObject().get("currentEstimateDay").getAsInt();
    }

    @Override
    public int getTargetDay() {
        String json = ApiClient.get("/api/assignments/estimate");
        return JsonParser.parseString(json).getAsJsonObject().get("targetDay").getAsInt();
    }

    @Override
    public int projectEstimateDay(int plannedPcs) {
        String json = ApiClient.get("/api/assignments/project-estimate?plannedPcs=" + plannedPcs);
        return JsonParser.parseString(json).getAsJsonObject().get("projectedEstimateDay").getAsInt();
    }

    @Override
    public void confirm(List<PlanLine> plan) {
        ApiClient.post("/api/assignments/confirm", plan);
    }
}