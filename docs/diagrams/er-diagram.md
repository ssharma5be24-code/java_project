# ParkSmart – Entity Relationship Diagram

```mermaid
erDiagram
    PARKING_FLOORS ||--o{ PARKING_SLOTS : contains
    PARKING_SLOTS ||--o{ PARKING_TICKETS : "used by"
    VEHICLES ||--o{ PARKING_TICKETS : "makes"
    PARKING_TICKETS ||--o| PAYMENTS : "paid by"
    PARKING_RATES }o..o{ VEHICLES : "tariff per vehicle_type"

    PARKING_FLOORS {
        INT floor_id PK
        TINYINT floor_number UK
        VARCHAR floor_name
    }
    PARKING_SLOTS {
        INT slot_id PK
        VARCHAR slot_code UK
        INT floor_id FK
        SMALLINT slot_number "UK(floor_id, slot_number)"
        VARCHAR slot_type "SMALL|MEDIUM|LARGE"
        VARCHAR status "AVAILABLE|OCCUPIED|MAINTENANCE"
    }
    VEHICLES {
        BIGINT vehicle_id PK
        VARCHAR registration_number UK
        VARCHAR vehicle_type "BIKE|CAR|TRUCK"
        VARCHAR customer_name "nullable"
        DATETIME created_at
    }
    PARKING_RATES {
        INT rate_id PK
        VARCHAR vehicle_type UK
        DECIMAL hourly_rate "CHECK > 0"
        DATETIME updated_at
    }
    PARKING_TICKETS {
        BIGINT ticket_id PK
        BIGINT vehicle_id FK
        INT slot_id FK
        DATETIME entry_time
        DATETIME exit_time "nullable, >= entry_time"
        VARCHAR ticket_status "ACTIVE|COMPLETED"
        INT billed_hours
        DECIMAL hourly_rate "snapshot"
        DECIMAL total_amount
        BIGINT active_vehicle_key "generated, UK"
        INT active_slot_key "generated, UK"
    }
    PAYMENTS {
        BIGINT payment_id PK
        BIGINT ticket_id "FK, UK"
        DECIMAL amount "CHECK >= 0"
        VARCHAR payment_method "CASH|UPI|CARD"
        VARCHAR payment_reference
        DATETIME payment_time
        VARCHAR payment_status
    }
```
