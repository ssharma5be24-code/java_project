package com.parksmart.config;

import com.parksmart.repository.ParkingRateRepository;
import com.parksmart.repository.ParkingSlotRepository;
import com.parksmart.repository.ParkingTicketRepository;
import com.parksmart.repository.PaymentRepository;
import com.parksmart.repository.ReportRepository;
import com.parksmart.repository.VehicleRepository;
import com.parksmart.service.BillingService;
import com.parksmart.service.ParkingAllocationService;
import com.parksmart.service.ParkingService;
import com.parksmart.service.ReportService;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.time.Clock;
import java.util.logging.Logger;

/**
 * Wires the application together once, when Tomcat starts the web app.
 * <p>
 * This is <b>manual dependency injection</b>: instead of a framework such as Spring,
 * this listener creates the connection pool, repositories and services exactly once
 * and stores the services as {@link ServletContext} attributes. Servlets then fetch
 * the ready-made services (see {@code BaseServlet}), so every request shares the same
 * stateless, thread-safe objects. On shutdown the pool is closed so that Tomcat can
 * undeploy the app without leaking connections.
 */
@WebListener
public class AppBootstrap implements ServletContextListener {

    public static final String PARKING_SERVICE = "parkingService";
    public static final String REPORT_SERVICE = "reportService";
    private static final String DATA_SOURCE = "dataSource";

    private static final Logger LOG = Logger.getLogger(AppBootstrap.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        DatabaseConfig config = DatabaseConfig.load();
        LOG.info("ParkSmart starting; database " + config.getUrl() + " as user " + config.getUser()
                + "; time zone " + config.getZone());

        HikariDataSource dataSource = config.createDataSource();
        TransactionManager tx = new TransactionManager(dataSource);
        Clock clock = Clock.system(config.getZone());

        ParkingService parkingService = new ParkingService(tx,
                new VehicleRepository(), new ParkingSlotRepository(), new ParkingTicketRepository(),
                new PaymentRepository(), new ParkingRateRepository(),
                new ParkingAllocationService(), new BillingService(), clock);
        ReportService reportService = new ReportService(tx, new ReportRepository(), clock);

        ServletContext ctx = event.getServletContext();
        ctx.setAttribute(DATA_SOURCE, dataSource);
        ctx.setAttribute(PARKING_SERVICE, parkingService);
        ctx.setAttribute(REPORT_SERVICE, reportService);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Object ds = event.getServletContext().getAttribute(DATA_SOURCE);
        if (ds instanceof HikariDataSource hikari) {
            hikari.close();
            LOG.info("ParkSmart connection pool closed");
        }
    }
}
