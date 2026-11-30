package com.parksmart.model;

import com.parksmart.util.Formats;

import java.math.BigDecimal;
import java.time.Duration;

/** Headline numbers for the Reports page (data transfer object). */
public class ReportSummary {

    private final long vehiclesServed;
    private final BigDecimal totalRevenue;
    private final Duration averageStay;
    private final String busiestFloorName;
    private final long busiestFloorTickets;

    public ReportSummary(long vehiclesServed, BigDecimal totalRevenue, Duration averageStay,
                         String busiestFloorName, long busiestFloorTickets) {
        this.vehiclesServed = vehiclesServed;
        this.totalRevenue = totalRevenue;
        this.averageStay = averageStay;
        this.busiestFloorName = busiestFloorName;
        this.busiestFloorTickets = busiestFloorTickets;
    }

    public long getVehiclesServed() {
        return vehiclesServed;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public String getTotalRevenueText() {
        return Formats.inr(totalRevenue);
    }

    public Duration getAverageStay() {
        return averageStay;
    }

    public String getAverageStayText() {
        return averageStay == null ? "—" : Formats.duration(averageStay);
    }

    public String getBusiestFloorName() {
        return busiestFloorName == null ? "—" : busiestFloorName;
    }

    public long getBusiestFloorTickets() {
        return busiestFloorTickets;
    }
}
