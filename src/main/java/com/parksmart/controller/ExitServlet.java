package com.parksmart.controller;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.ParkingException;
import com.parksmart.service.ParkingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** GET /exit?q= - find a parked vehicle by ticket code or registration and show its bill. */
@WebServlet(urlPatterns = {"/exit"})
public class ExitServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q = param(req, "q");
        if (q != null) {
            lookup(parkingService(), req, q);
        }
        render(req, resp, "exit", "Vehicle Exit", "exit");
    }

    /** Shared with {@link CheckoutServlet} to re-display the bill after a payment error. */
    static void lookup(ParkingService service, HttpServletRequest req, String q) {
        req.setAttribute("q", q);
        req.setAttribute("paymentMethods", PaymentMethodType.values());
        try {
            req.setAttribute("preview", service.quoteExit(q));
        } catch (ParkingException e) {
            req.setAttribute("lookupError", e.getMessage());
        }
    }
}
