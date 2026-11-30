package com.parksmart.controller;

import com.parksmart.exception.ParkingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** GET /receipt?id=&lt;ticket id&gt; - printable payment receipt. */
@WebServlet(urlPatterns = {"/receipt"})
public class ReceiptServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = idParam(req, "id");
        if (id <= 0) {
            showError(req, resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid receipt", "The ticket number is missing or invalid.");
            return;
        }
        try {
            req.setAttribute("receipt", parkingService().getReceipt(id));
            render(req, resp, "receipt", "Payment Receipt", "exit");
        } catch (ParkingException e) {
            showError(req, resp, HttpServletResponse.SC_NOT_FOUND, "Receipt not found", e.getMessage());
        }
    }
}
