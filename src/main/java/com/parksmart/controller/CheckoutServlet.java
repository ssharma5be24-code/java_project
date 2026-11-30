package com.parksmart.controller;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.ParkingException;
import com.parksmart.exception.PaymentException;
import com.parksmart.model.Payment;
import com.parksmart.service.payment.PaymentDetails;
import com.parksmart.util.TicketCodes;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * POST /checkout - pays for and closes a ticket. The amount is NOT read from the form:
 * the service recomputes it from the database. Success redirects to the receipt (PRG),
 * so refreshing the receipt cannot charge twice; a re-POST is rejected by the service.
 */
@WebServlet(urlPatterns = {"/checkout"})
public class CheckoutServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long ticketId = idParam(req, "ticketId");
        if (ticketId <= 0) {
            showError(req, resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid ticket", "The ticket number is missing or invalid.");
            return;
        }
        String methodParam = param(req, "paymentMethod");
        try {
            PaymentMethodType method = parseMethod(methodParam);
            PaymentDetails details = new PaymentDetails(reference(req), req.getParameter("amountTendered"));
            Payment payment = parkingService().checkout(ticketId, method, details);
            flash(req, "success", "Payment of " + payment.getAmountText() + " received. Slot released.");
            redirect(req, resp, "/receipt?id=" + ticketId);
        } catch (ParkingException e) {
            // Back to the exit page for this ticket, with the error and the user's inputs.
            ExitServlet.lookup(parkingService(), req, TicketCodes.format(ticketId));
            req.setAttribute("paymentError", e.getMessage());
            req.setAttribute("formMethod", methodParam);
            req.setAttribute("formReference", reference(req));
            req.setAttribute("formTendered", req.getParameter("amountTendered"));
            req.setAttribute("failedTicketId", ticketId);
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(req, resp, "exit", "Vehicle Exit", "exit");
        }
    }

    /**
     * The UPI and card inputs share the name "paymentReference"; app.js disables the
     * hidden one, but without JavaScript both are sent, so take the first non-blank value.
     */
    private static String reference(HttpServletRequest req) {
        String[] values = req.getParameterValues("paymentReference");
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.isBlank()) {
                    return v.trim();
                }
            }
        }
        return null;
    }

    private static PaymentMethodType parseMethod(String value) throws PaymentException {
        if (value == null) {
            throw new PaymentException("Please choose a payment method.");
        }
        try {
            return PaymentMethodType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new PaymentException("Unknown payment method: " + value);
        }
    }
}
