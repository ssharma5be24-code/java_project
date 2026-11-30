# ParkSmart – Class Diagrams

The design is shown in three parts so each stays readable. The PlantUML source
`class-diagram.puml` contains the same classes in one diagram.

## (a) Domain model

```mermaid
classDiagram
    direction LR
    class Vehicle {
        <<abstract>>
        -Long id
        -String registrationNumber
        -String customerName
        -LocalDateTime createdAt
        +getType()* VehicleType
        +getCompatibleSlotTypes()* List~SlotType~
        +canParkIn(SlotType) boolean
    }
    class Bike {
        +getType() VehicleType
        +getCompatibleSlotTypes() List~SlotType~
    }
    class Car {
        +getType() VehicleType
        +getCompatibleSlotTypes() List~SlotType~
    }
    class Truck {
        +getType() VehicleType
        +getCompatibleSlotTypes() List~SlotType~
    }
    Vehicle <|-- Bike
    Vehicle <|-- Car
    Vehicle <|-- Truck
    class VehicleFactory { +create(VehicleType, String, String)$ Vehicle }
    VehicleFactory ..> Vehicle : creates

    class ParkingFloor {
        -int floorId
        -int floorNumber
        -String floorName
        -List~ParkingSlot~ slots
        +addSlot(ParkingSlot)
        +availableCount() int
        +occupiedCount() int
        +occupancyPercent() double
    }
    class ParkingSlot {
        -int slotId
        -String slotCode
        -int floorNumber
        -int slotNumber
        -SlotType slotType
        -SlotStatus status
        +isAvailable() boolean
    }
    ParkingFloor "1" *-- "many" ParkingSlot : owns
    class ParkingTicket {
        -long ticketId
        -LocalDateTime entryTime
        -LocalDateTime exitTime
        -TicketStatus status
        -Integer billedHours
        -BigDecimal hourlyRate
        -BigDecimal totalAmount
        +getTicketCode() String
        +isActive() boolean
    }
    ParkingTicket "many" --> "1" Vehicle
    ParkingTicket "many" --> "1" ParkingSlot
    class Payment {
        -Long paymentId
        -long ticketId
        -BigDecimal amount
        -PaymentMethodType method
        -String reference
    }
    Payment "0..1" --> "1" ParkingTicket
    class BillQuote {
        <<immutable>>
        -Duration duration
        -int billedHours
        -BigDecimal hourlyRate
        -BigDecimal amount
        +getDurationText() String
    }

```

## (b) Services, payment strategies and repositories

```mermaid
classDiagram
    direction LR
    class ParkingAllocationService { +selectBestSlot(Vehicle, List~ParkingSlot~) Optional~ParkingSlot~ }
    class BillingService { +quote(LocalDateTime, LocalDateTime, BigDecimal) BillQuote }
    class PaymentMethod {
        <<interface>>
        +type() PaymentMethodType
        +validateAndDescribe(PaymentDetails, BigDecimal) String
    }
    class CashPayment
    class UpiPayment
    class CardPayment
    PaymentMethod <|.. CashPayment
    PaymentMethod <|.. UpiPayment
    PaymentMethod <|.. CardPayment
    class PaymentMethodFactory {
        -EnumMap METHODS$
        +forType(PaymentMethodType)$ PaymentMethod
    }
    PaymentMethodFactory o-- PaymentMethod

    class ParkingService {
        -Clock clock
        +parkVehicle(String, String, String) ParkingTicket
        +quoteExit(String) ExitPreview
        +checkout(long, PaymentMethodType, PaymentDetails) Payment
        +setSlotMaintenance(int, boolean) String
        +searchRecords(RecordFilter, int, int) Page~TicketRecord~
    }
    ParkingService --> ParkingAllocationService
    ParkingService --> BillingService
    ParkingService ..> PaymentMethodFactory
    ParkingService --> TransactionManager
    class TransactionManager {
        +inTransaction(TransactionCallback~R~) R
        +withConnection(TransactionCallback~R~) R
    }
    class Repository~T,ID~ {
        <<interface>>
        +findById(Connection, ID) Optional~T~
        +findAll(Connection) List~T~
    }
    Repository <|.. VehicleRepository
    Repository <|.. ParkingSlotRepository
    Repository <|.. ParkingTicketRepository
    Repository <|.. PaymentRepository
    Repository <|.. ParkingRateRepository
    class ParkingSlotRepository {
        +findAvailableByTypes(Connection, Collection) List
        +claimSlot(Connection, int) boolean
        +releaseSlot(Connection, int) boolean
        +findLayout(Connection) List~ParkingFloor~
    }
    ParkingService --> VehicleRepository
    ParkingService --> ParkingSlotRepository
    ParkingService --> ParkingTicketRepository
    ParkingService --> PaymentRepository
    ParkingService --> ParkingRateRepository

```

## (c) Exception hierarchy

```mermaid
classDiagram
    direction TB
    class ParkingException { <<checked>> }
    ParkingException <|-- ParkingFullException
    ParkingException <|-- NoCompatibleSlotException
    ParkingException <|-- DuplicateVehicleException
    ParkingException <|-- InvalidVehicleException
    ParkingException <|-- InvalidTicketException
    ParkingException <|-- SlotUnavailableException
    ParkingException <|-- PaymentException
```
