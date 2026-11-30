package com.parksmart.controller;

import com.parksmart.config.AppBootstrap;
import com.parksmart.exception.DatabaseOperationException;
import com.parksmart.service.ParkingService;
import com.parksmart.service.ReportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Common plumbing for all controllers (template for the thin-controller pattern):
 * access to the services created by {@link AppBootstrap}, rendering a JSP inside the
 * shared layout, flash messages for Post/Redirect/Get, and a safety net that turns
 * unexpected errors into a friendly error page (full details go to the log only).
 */
public abstract class BaseServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(BaseServlet.class.getName());
    static final String FLASH = "flash";

    protected ParkingService parkingService() {
        return (ParkingService) getServletContext().getAttribute(AppBootstrap.PARKING_SERVICE);
    }

    protected ReportService reportService() {
        return (ReportService) getServletContext().getAttribute(AppBootstrap.REPORT_SERVICE);
    }

    /**
     * Wraps every request: database problems and programming errors are logged with
     * their stack trace and the user sees a generic message (never SQL or stack traces).
     */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            super.service(req, resp);
        } catch (DatabaseOperationException e) {
            LOG.log(Level.SEVERE, "Database error on " + req.getMethod() + " " + req.getRequestURI(), e);
            showError(req, resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Database unavailable",
                    "The parking database could not be reached. Please check that MySQL is running and try again.");
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unexpected error on " + req.getMethod() + " " + req.getRequestURI(), e);
            showError(req, resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Something went wrong",
                    "An unexpected error occurred. The details have been logged for the administrator.");
        }
    }

    /** Forwards to {@code /WEB-INF/views/<view>.jsp} with the page title and active menu item set. */
    protected void render(HttpServletRequest req, HttpServletResponse resp, String view, String title, String nav)
            throws ServletException, IOException {
        req.setAttribute("pageTitle", title);
        req.setAttribute("activeNav", nav);
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, resp);
    }

    protected void showError(HttpServletRequest req, HttpServletResponse resp, int status, String title, String message)
            throws ServletException, IOException {
        if (resp.isCommitted()) {
            return;
        }
        resp.resetBuffer();
        resp.setStatus(status);
        req.setAttribute("errorTitle", title);
        req.setAttribute("errorMessage", message);
        render(req, resp, "error", title, "");
    }

    /** Stores a one-time message shown on the next page (removed after display). */
    protected void flash(HttpServletRequest req, String type, String message) {
        HttpSession session = req.getSession();
        session.setAttribute(FLASH, new FlashMessage(type, message));
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    /** Trimmed parameter, or null if missing/blank. */
    protected static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    /** Parses a positive long id parameter, or returns -1 if missing/invalid. */
    protected static long idParam(HttpServletRequest req, String name) {
        String v = param(req, name);
        if (v == null) {
            return -1;
        }
        try {
            long id = Long.parseLong(v);
            return id > 0 ? id : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
