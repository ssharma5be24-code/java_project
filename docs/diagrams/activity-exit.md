# ParkSmart – Activity Diagram: Vehicle Exit, Billing & Payment

```mermaid
flowchart TD
    A([Operator enters ticket code or registration]) --> B{Looks like ticket code?}
    B -->|PS-… or digits| C[Find ticket by id]
    B -->|otherwise| D[Normalise reg → find ACTIVE ticket]
    C & D --> E{ACTIVE ticket found?}
    E -->|not found| X1[/InvalidTicketException: not found/]
    E -->|completed| X2[/InvalidTicketException: already checked out/]
    E -->|yes| F["BillingService.quote(entry, now, rate)<br/>hours = max(1, ceil(seconds/3600))"]
    F --> G[Show billing breakdown + payment form]
    G --> H([Operator chooses Cash / UPI / Card, submits])
    H --> T[[BEGIN TRANSACTION]]
    T --> I[Lock ticket SELECT … FOR UPDATE]
    I --> J{Still ACTIVE?}
    J -->|no| X3[/already checked out – duplicate POST/]
    J -->|yes| K[Recompute bill on server from DB rate + Clock]
    K --> L{PaymentMethod.validateAndDescribe}
    L -->|invalid| X4[/PaymentException → form re-shown/]
    L -->|valid| M[INSERT payment · UNIQUE ticket_id]
    M --> N[UPDATE ticket → COMPLETED with bill snapshot]
    N --> O[UPDATE slot → AVAILABLE]
    O --> P[[COMMIT]]
    P --> Q([302 redirect → /receipt?id=…])
    X3 & X4 --> RB[[ROLLBACK]]
```
