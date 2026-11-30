package com.parksmart.controller;

import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;
import com.parksmart.exception.ParkingException;
import com.parksmart.model.ParkingFloor;
import com.parksmart.model.ParkingSlot;
import com.parksmart.model.ParkingTicket;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * GET /entry shows the vehicle entry form; POST /entry parks the vehicle.
 * <p>
 * Post/Redirect/Get: on success the browser is redirected to the ticket page, so
 * pressing F5 there cannot submit the form (and park the vehicle) twice. On a business
 * error the form is shown again with the message and the values the user typed.
 */
@WebServlet(urlPatterns = {"/entry"})
public class EntryServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        showForm(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String registration = req.getParameter("registrationNumber");
        String type = req.getParameter("vehicleType");
        String name = req.getParameter("customerName");
        try {
            ParkingTicket ticket = parkingService().parkVehicle(registration, type, name);
            flash(req, "success", "Vehicle " + ticket.getVehicle().getRegistrationNumber() + " parked at "
                    + ticket.getSlot().getSlotCode() + ". Ticket " + ticket.getTicketCode() + " issued.");
            redirect(req, resp, "/ticket?id=" + ticket.getTicketId() + "&new=1");
        } catch (ParkingException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("errorType", e.getClass().getSimpleName());
            req.setAttribute("formRegistration", registration);
            req.setAttribute("formVehicleType", type);
            req.setAttribute("formCustomerName", name);
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showForm(req, resp);
        }
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Free slots per size, so the operator sees capacity before submitting.
        Map<SlotType, Integer> free = new EnumMap<>(SlotType.class);
        for (SlotType t : SlotType.values()) {
            free.put(t, 0);
        }
        for (ParkingFloor f : parkingService().getLayout()) {
            for (ParkingSlot s : f.getSlots()) {
                if (s.isAvailable()) {
                    free.merge(s.getSlotType(), 1, Integer::sum);
                }
            }
        }
        req.setAttribute("freeBySize", free);
        req.setAttribute("rates", parkingService().getRates());
        req.setAttribute("vehicleTypes", VehicleType.values());
        render(req, resp, "entry", "Vehicle Entry", "entry");
    }
}
