# ParkSmart – Activity Diagram: Vehicle Entry & Slot Allocation

```mermaid
flowchart TD
    A([Operator submits entry form]) --> B[Normalise + validate registration and type]
    B -->|invalid| X1[/InvalidVehicleException → form re-shown with message/]
    B -->|valid| T[[BEGIN TRANSACTION]]
    T --> C{Vehicle exists?<br/>SELECT … FOR UPDATE}
    C -->|yes, different type| X2[/InvalidVehicleException/]
    C -->|no| C2[INSERT vehicle]
    C -->|yes, same type| D
    C2 --> D{Active ticket for vehicle?}
    D -->|yes| X3[/DuplicateVehicleException/]
    D -->|no| E[Load AVAILABLE slots of compatible sizes]
    E --> F{Any candidate?}
    F -->|no, 0 slots free at all| X4[/ParkingFullException/]
    F -->|no, other sizes free| X5[/NoCompatibleSlotException/]
    F -->|yes| G["selectBestSlot: min by (size rank, floor, slot no.) – O(n)"]
    G --> H{"claimSlot: UPDATE … SET OCCUPIED<br/>WHERE id=? AND status='AVAILABLE'<br/>rows = 1?"}
    H -->|0 rows – another counter won| I{attempt < 3?}
    I -->|yes| E
    I -->|no| X6[/SlotUnavailableException/]
    H -->|1 row| J[INSERT ACTIVE ticket with entry time from Clock]
    J --> K[[COMMIT]]
    K --> L([302 redirect → /ticket?id=… · ticket printed])
    X2 & X3 & X4 & X5 & X6 --> RB[[ROLLBACK – nothing changed]]
```
