package com.parksmart.service;

import com.parksmart.config.TransactionManager;
import com.parksmart.enums.SlotStatus;
import com.parksmart.model.DailyRevenue;
import com.parksmart.model.DashboardStats;
import com.parksmart.model.FloorOccupancy;
import com.parksmart.model.ReportSummary;
import com.parksmart.model.TypeCount;
import com.parksmart.repository.ReportRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Assembles the read-only statistics shown on the Dashboard and Reports pages from
 * {@link ReportRepository} queries. "Today" is derived from the injected clock.
 */
public class ReportService {

    private final TransactionManager tx;
    private final ReportRepository reports;
    private final Clock clock;

    public ReportService(TransactionManager tx, ReportRepository reports, Clock clock) {
        this.tx = tx;
        this.reports = reports;
        this.clock = clock;
    }

    public DashboardStats dashboardStats() {
        LocalDate today = LocalDate.now(clock);
        return tx.read(conn -> {
            Map<SlotStatus, Integer> counts = reports.slotStatusCounts(conn);
            int occupied = counts.get(SlotStatus.OCCUPIED);
            int available = counts.get(SlotStatus.AVAILABLE);
            int maintenance = counts.get(SlotStatus.MAINTENANCE);
            BigDecimal todayRevenue = reports.revenueBetween(conn, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
            long todayEntries = reports.entriesBetween(conn, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
            return new DashboardStats(occupied + available + maintenance, occupied, available, maintenance,
                    reports.completedTicketCount(conn), reports.totalRevenue(conn), todayRevenue, todayEntries);
        });
    }

    public List<FloorOccupancy> floorOccupancy() {
        return tx.read(reports::floorOccupancy);
    }

    public List<TypeCount> parkedTypeDistribution() {
        return tx.read(reports::parkedTypeDistribution);
    }

    public List<TypeCount> servedTypeDistribution() {
        return tx.read(reports::servedTypeDistribution);
    }

    /** Revenue for the last {@code days} days including today, zero-filled. */
    public List<DailyRevenue> dailyRevenue(int days) {
        LocalDate today = LocalDate.now(clock);
        return tx.read(conn -> reports.dailyRevenue(conn, today, days));
    }

    public ReportSummary reportSummary() {
        return tx.read(conn -> {
            Optional<Map.Entry<String, Long>> busiest = reports.busiestFloor(conn);
            Optional<Duration> avg = reports.averageStay(conn);
            return new ReportSummary(reports.completedTicketCount(conn), reports.totalRevenue(conn), avg.orElse(null),
                    busiest.map(Map.Entry::getKey).orElse(null), busiest.map(Map.Entry::getValue).orElse(0L));
        });
    }
}
