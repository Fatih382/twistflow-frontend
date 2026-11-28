package com.twistflow.service.api;

import com.google.gson.reflect.TypeToken;
import com.twistflow.model.AlertItem;
import com.twistflow.model.CapacityItem;
import com.twistflow.model.Kpi;
import com.twistflow.model.OrderSummary;
import com.twistflow.service.DashboardService;
import java.lang.reflect.Type;
import java.util.List;

public class ApiDashboardService implements DashboardService {

    private static final Type KPI_LIST = new TypeToken<List<Kpi>>() {}.getType();
    private static final Type ORDER_LIST = new TypeToken<List<OrderSummary>>() {}.getType();
    private static final Type ALERT_LIST = new TypeToken<List<AlertItem>>() {}.getType();
    private static final Type CAP_LIST = new TypeToken<List<CapacityItem>>() {}.getType();

    @Override
    public List<Kpi> getKpis() {
        String json = ApiClient.get("/api/dashboard/kpis");
        return ApiClient.gson().fromJson(json, KPI_LIST);
    }

    @Override
    public List<OrderSummary> getActiveOrders() {
        String json = ApiClient.get("/api/dashboard/orders");
        return ApiClient.gson().fromJson(json, ORDER_LIST);
    }

    @Override
    public List<AlertItem> getAlerts() {
        String json = ApiClient.get("/api/dashboard/alerts");
        return ApiClient.gson().fromJson(json, ALERT_LIST);
    }

    @Override
    public List<CapacityItem> getCapacities() {
        String json = ApiClient.get("/api/dashboard/capacities");
        return ApiClient.gson().fromJson(json, CAP_LIST);
    }
}