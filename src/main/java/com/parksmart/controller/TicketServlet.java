package com.parksmart.controller;

import com.parksmart.exception.ParkingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** GET /ticket?id= - printable parking ticket. */
@WebServlet(urlPatterns = {"/ticket"})
public class TicketServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = idParam(req, "id");
        if (id <= 0) {
            showError(req, resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid ticket", "The ticket number is missing or invalid.");
            return;
        }
        try {
            req.setAttribute("ticket", parkingService().getTicket(id));
            req.setAttribute("rates", parkingService().getRates());
            req.setAttribute("isNew", "1".equals(req.getParameter("new")));
            render(req, resp, "ticket", "Parking Ticket", "entry");
        } catch (ParkingException e) {
            showError(req, resp, HttpServletResponse.SC_NOT_FOUND, "Ticket not found", e.getMessage());
        }
    }
}
