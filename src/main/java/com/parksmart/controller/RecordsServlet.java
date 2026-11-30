package com.parksmart.controller;

import com.parksmart.enums.TicketStatus;
import com.parksmart.enums.VehicleType;
import com.parksmart.exception.InvalidTicketException;
import com.parksmart.model.RecordFilter;
import com.parksmart.util.RegistrationValidator;
import com.parksmart.util.TicketCodes;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * GET /records - paginated, filterable ticket history. Invalid filter values are
 * ignored with a warning instead of failing the whole page.
 */
@WebServlet(urlPatterns = {"/records"})
public class RecordsServlet extends BaseServlet {

    static final int PAGE_SIZE = 25;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<String> warnings = new ArrayList<>();
        RecordFilter filter = new RecordFilter();

        String reg = param(req, "reg");
        if (reg != null) {
            filter.setRegistration(RegistrationValidator.normalize(reg));
        }
        String ticket = param(req, "ticket");
        if (ticket != null) {
            try {
                filter.setTicketId(TicketCodes.parse(ticket));
            } catch (InvalidTicketException e) {
                warnings.add(e.getMessage());
            }
        }
        String type = param(req, "type");
        if (type != null) {
            try {
                filter.setVehicleType(VehicleType.valueOf(type.toUpperCase()));
            } catch (IllegalArgumentException e) {
                warnings.add("Unknown vehicle type '" + type + "' ignored.");
            }
        }
        String status = param(req, "status");
        if (status != null) {
            try {
                filter.setStatus(TicketStatus.valueOf(status.toUpperCase()));
            } catch (IllegalArgumentException e) {
                warnings.add("Unknown status '" + status + "' ignored.");
            }
        }
        filter.setFromDate(parseDate(param(req, "from"), "From", warnings));
        filter.setToDate(parseDate(param(req, "to"), "To", warnings));
        if (filter.getFromDate() != null && filter.getToDate() != null && filter.getToDate().isBefore(filter.getFromDate())) {
            warnings.add("'To' date is before 'From' date, so no records can match.");
        }

        int page = (int) Math.max(1, idParam(req, "page"));
        req.setAttribute("filter", filter);
        req.setAttribute("warnings", warnings);
        req.setAttribute("result", parkingService().searchRecords(filter, page, PAGE_SIZE));
        req.setAttribute("vehicleTypes", VehicleType.values());
        req.setAttribute("statuses", TicketStatus.values());
        render(req, resp, "records", "Records", "records");
    }

    private static LocalDate parseDate(String value, String label, List<String> warnings) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            warnings.add(label + " date '" + value + "' is not a valid date (yyyy-mm-dd) and was ignored.");
            return null;
        }
    }
}
