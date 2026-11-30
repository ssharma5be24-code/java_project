package com.parksmart.model;

import com.parksmart.enums.TicketStatus;
import com.parksmart.enums.VehicleType;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Search criteria for the Records page. Every field is optional (null = no filter).
 * The repository turns the non-null fields into a dynamic, fully parameterised WHERE clause.
 */
public class RecordFilter {

    private String registration;   // partial match (LIKE %x%)
    private Long ticketId;         // exact match
    private VehicleType vehicleType;
    private TicketStatus status;
    private LocalDate fromDate;    // entry_time >= fromDate 00:00
    private LocalDate toDate;      // entry_time <  toDate+1 00:00

    public String getRegistration() {
        return registration;
    }

    public void setRegistration(String registration) {
        this.registration = registration;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public void setTicketId(Long ticketId) {
        this.ticketId = ticketId;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public void setFromDate(LocalDate fromDate) {
        this.fromDate = fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public void setToDate(LocalDate toDate) {
        this.toDate = toDate;
    }

    /**
     * URL query string of the active filters (without {@code page}), used to build
     * pagination and tab links that keep the current filters.
     * LinkedHashMap keeps the parameters in a stable, readable order.
     */
    public String toQueryString() {
        Map<String, String> params = new LinkedHashMap<>();
        if (registration != null) {
            params.put("reg", registration);
        }
        if (ticketId != null) {
            params.put("ticket", String.valueOf(ticketId));
        }
        if (vehicleType != null) {
            params.put("type", vehicleType.name());
        }
        if (status != null) {
            params.put("status", status.name());
        }
        if (fromDate != null) {
            params.put("from", fromDate.toString());
        }
        if (toDate != null) {
            params.put("to", toDate.toString());
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    /** Same as {@link #toQueryString()} but without the status filter (for the status tabs). */
    public String toQueryStringWithoutStatus() {
        TicketStatus saved = status;
        status = null;
        try {
            return toQueryString();
        } finally {
            status = saved;
        }
    }

    public boolean isUnfiltered() {
        return registration == null && ticketId == null && vehicleType == null
                && status == null && fromDate == null && toDate == null;
    }
}
