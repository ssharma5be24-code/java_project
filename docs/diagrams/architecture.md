# ParkSmart – System Architecture

```mermaid
flowchart TB
    subgraph Client["Browser (Bootstrap 5.3 + Chart.js 4, served offline)"]
        UI["HTML pages · forms · charts · app.js"]
    end
    subgraph Tomcat["Apache Tomcat 10.1 (Jakarta Servlet 6.0 / JSP 3.1)"]
        F["EncodingFilter (UTF-8)"]
        subgraph C["Controller layer – @WebServlet"]
            S1["Dashboard · Layout · Maintenance"]
            S2["Entry · Ticket"]
            S3["Exit · Checkout · Receipt"]
            S4["Records · Reports"]
        end
        subgraph V["View layer – JSP + JSTL (WEB-INF/views)"]
            J["dashboard · layout · entry · ticket · exit · receipt · records · reports · error"]
        end
        subgraph SV["Service layer"]
            PS["ParkingService"]
            RS["ReportService"]
            AL["ParkingAllocationService"]
            BL["BillingService"]
            PM["PaymentMethod strategies"]
        end
        subgraph R["Repository layer – JDBC"]
            RP["Vehicle · ParkingSlot · ParkingTicket · Payment · ParkingRate · Report repositories"]
        end
        TM["TransactionManager"]
        HK["HikariCP connection pool"]
        BOOT["AppBootstrap (@WebListener) – wires everything once"]
    end
    DB[("MySQL 8 · InnoDB<br/>parksmart database")]

    UI -- "HTTP GET/POST" --> F --> C
    C -- "request attributes, forward" --> V
    V -- "HTML" --> UI
    C --> SV
    PS --> AL
    PS --> BL
    PS --> PM
    SV --> TM --> HK
    SV --> R
    R -- "PreparedStatement" --> HK
    HK -- "JDBC (Connector/J)" --> DB
    BOOT -.creates.-> SV
    BOOT -.creates.-> HK
```
