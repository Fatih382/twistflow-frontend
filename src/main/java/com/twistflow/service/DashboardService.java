package com.twistflow.service;

import com.twistflow.model.AlertItem;
import com.twistflow.model.CapacityItem;
import com.twistflow.model.Kpi;
import com.twistflow.model.OrderSummary;
import java.util.List;

/**
 * KONTRAK antara Front End dan Back End untuk layar Dashboard.
 * Front End hanya memanggil interface ini. Back End nanti membuat
 * implementasi aslinya (JDBC/REST) tanpa mengubah kode layar.
 */
public interface DashboardService {

    List<Kpi> getKpis();

    List<OrderSummary> getActiveOrders();

    List<AlertItem> getAlerts();

    List<CapacityItem> getCapacities();
}
