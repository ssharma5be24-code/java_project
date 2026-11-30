package com.parksmart.controller;

import com.parksmart.model.DashboardStats;
import com.parksmart.model.FloorOccupancy;
import com.parksmart.model.TypeCount;
import com.parksmart.service.ReportService;
import com.parksmart.util.Json;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /dashboard - KPI cards, charts and recent activity. */
@WebServlet(urlPatterns = {"/dashboard"})
public class DashboardServlet extends BaseServlet {

    static final int RECENT_ROWS = 8;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ReportService reports = reportService();
        DashboardStats stats = reports.dashboardStats();
        List<FloorOccupancy> floors = reports.floorOccupancy();
        List<TypeCount> parked = reports.parkedTypeDistribution();

        req.setAttribute("stats", stats);
        req.setAttribute("floors", floors);
        req.setAttribute("parkedTypes", parked);
        req.setAttribute("recent", parkingService().recentActivity(RECENT_ROWS));
        req.setAttribute("chartJson", Json.write(chartData(stats, floors, parked)));
        render(req, resp, "dashboard", "Dashboard", "dashboard");
    }

    /** Builds the chart series; LinkedHashMap keeps the JSON keys in insertion order. */
    private static Map<String, Object> chartData(DashboardStats s, List<FloorOccupancy> floors, List<TypeCount> parked) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("occupancy", List.of(s.getOccupiedSlots(), s.getAvailableSlots(), s.getMaintenanceSlots()));

        List<String> floorLabels = new ArrayList<>();
        List<Integer> occ = new ArrayList<>();
        List<Integer> avail = new ArrayList<>();
        List<Integer> maint = new ArrayList<>();
        for (FloorOccupancy f : floors) {
            floorLabels.add(f.getFloorName());
            occ.add(f.getOccupied());
            avail.add(f.getAvailable());
            maint.add(f.getMaintenance());
        }
        Map<String, Object> floorData = new LinkedHashMap<>();
        floorData.put("labels", floorLabels);
        floorData.put("occupied", occ);
        floorData.put("available", avail);
        floorData.put("maintenance", maint);
        data.put("floors", floorData);

        List<String> typeLabels = new ArrayList<>();
        List<Long> typeCounts = new ArrayList<>();
        for (TypeCount t : parked) {
            typeLabels.add(t.getLabel());
            typeCounts.add(t.getCount());
        }
        data.put("types", Map.of("labels", typeLabels, "counts", typeCounts));
        return data;
    }
}
