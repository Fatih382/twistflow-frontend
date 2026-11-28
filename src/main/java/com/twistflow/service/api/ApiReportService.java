package com.twistflow.service.api;

import com.google.gson.reflect.TypeToken;
import com.twistflow.model.ReportData;
import com.twistflow.service.ReportService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ApiReportService implements ReportService {

    private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();

    @Override
    public List<String> getPeriods() {
        String json = ApiClient.get("/api/reports/periods");
        return ApiClient.gson().fromJson(json, STRING_LIST);
    }

    @Override
    public ReportData getReport(String period) {
        String encoded = URLEncoder.encode(period, StandardCharsets.UTF_8);
        String json = ApiClient.get("/api/reports?period=" + encoded);
        return ApiClient.gson().fromJson(json, ReportData.class);
    }
}