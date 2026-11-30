# ParkSmart – Use Case Diagram

```mermaid
flowchart LR
    OP(["👤 Parking Operator"])
    MG(["👤 Facility Manager"])
    subgraph SYS["ParkSmart System"]
        UC1(("Register vehicle entry"))
        UC2(("Allocate best-fit slot"))
        UC3(("Print parking ticket"))
        UC4(("Look up parked vehicle"))
        UC5(("Calculate bill"))
        UC6(("Record payment<br/>Cash / UPI / Card"))
        UC7(("Print receipt"))
        UC8(("View parking layout"))
        UC9(("Toggle slot maintenance"))
        UC10(("Search records"))
        UC11(("View dashboard"))
        UC12(("View reports & analytics"))
    end
    OP --- UC1
    OP --- UC4
    OP --- UC6
    OP --- UC8
    OP --- UC10
    OP --- UC11
    MG --- UC9
    MG --- UC12
    MG --- UC10
    MG --- UC11
    UC1 -. "«include»" .-> UC2
    UC1 -. "«include»" .-> UC3
    UC6 -. "«include»" .-> UC5
    UC4 -. "«include»" .-> UC5
    UC6 -. "«include»" .-> UC7
```
