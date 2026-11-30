package com.parksmart.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** GET /layout - every floor as a grid of slot tiles. */
@WebServlet(urlPatterns = {"/layout"})
public class LayoutServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("floors", parkingService().getLayout());
        req.setAttribute("stats", reportService().dashboardStats());
        render(req, resp, "layout", "Parking Layout", "layout");
    }
}
