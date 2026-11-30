package com.parksmart.controller;

import com.parksmart.model.DailyRevenue;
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

/** GET /reports - analytics: revenue trend, type distribution, floor occupancy. */
@WebServlet(urlPatterns = {"/reports"})
public class ReportsServlet extends BaseServlet {

    static final int TREND_DAYS = 7;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ReportService reports = reportService();
        List<DailyRevenue> daily = reports.dailyRevenue(TREND_DAYS);
        List<TypeCount> served = reports.servedTypeDistribution();
        List<FloorOccupancy> floors = reports.floorOccupancy();

        req.setAttribute("summary", reports.reportSummary());
        req.setAttribute("daily", daily);
        req.setAttribute("served", served);
        req.setAttribute("floors", floors);
        // EL cannot look up an enum-keyed map with the String key held by TypeCount,
        // so expose the rates keyed by the enum name as well.
        Map<String, Object> ratesByName = new LinkedHashMap<>();
        parkingService().getRates().forEach((type, rate) -> ratesByName.put(type.name(), rate));
        req.setAttribute("ratesByName", ratesByName);

        Map<String, Object> chart = new LinkedHashMap<>();
        List<String> days = new ArrayList<>();
        List<Object> amounts = new ArrayList<>();
        List<Long> visits = new ArrayList<>();
        for (DailyRevenue d : daily) {
            days.add(d.getLabel());
            amounts.add(d.getAmount());
            visits.add(d.getTickets());
        }
        chart.put("revenue", Map.of("labels", days, "amounts", amounts, "visits", visits));
        List<String> typeLabels = new ArrayList<>();
        List<Long> typeCounts = new ArrayList<>();
        for (TypeCount t : served) {
            typeLabels.add(t.getLabel());
            typeCounts.add(t.getCount());
        }
        chart.put("types", Map.of("labels", typeLabels, "counts", typeCounts));
        List<String> floorLabels = new ArrayList<>();
        List<Double> floorPct = new ArrayList<>();
        for (FloorOccupancy f : floors) {
            floorLabels.add(f.getFloorName());
            floorPct.add(f.getOccupancyPercent());
        }
        chart.put("floors", Map.of("labels", floorLabels, "percent", floorPct));
        req.setAttribute("chartJson", Json.write(chart));
        render(req, resp, "reports", "Reports & Analytics", "reports");
    }
}
