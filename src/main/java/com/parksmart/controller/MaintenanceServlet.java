package com.parksmart.controller;

import com.parksmart.exception.ParkingException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** POST /slots/maintenance - put a free slot under maintenance or back into service. */
@WebServlet(urlPatterns = {"/slots/maintenance"})
public class MaintenanceServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long slotId = idParam(req, "slotId");
        String action = param(req, "action");
        if (slotId <= 0 || !("enable".equals(action) || "disable".equals(action))) {
            flash(req, "danger", "Invalid maintenance request.");
            redirect(req, resp, "/layout");
            return;
        }
        boolean enable = "enable".equals(action);
        try {
            String code = parkingService().setSlotMaintenance((int) slotId, enable);
            flash(req, "success", enable
                    ? "Slot " + code + " is now under maintenance and will not be allocated."
                    : "Slot " + code + " is back in service.");
        } catch (ParkingException e) {
            flash(req, "danger", e.getMessage());
        }
        redirect(req, resp, "/layout");
    }
}
