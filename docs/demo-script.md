# ParkSmart – 14-Step Demo Script (≈ 10 minutes)

## Before the demo (5 minutes earlier)

1. Start MySQL and Tomcat 10.1 (WAR already deployed).
2. Reset the database to the clean demo state **from the project folder**:
   ```bash
   mysql -u root -p < database/reset-demo.sql
   ```
   This recreates 3 floors × 20 slots, 124 completed sample visits over the last 14 days,
   10 vehicles currently parked and one slot (F3-S05) under maintenance. All times are relative
   to the moment you run it — run it **just before** the demo so the numbers below hold.
3. Open `http://localhost:8080/ParkSmart/` in a maximised browser window. Close other tabs.
4. Keep this script open on a second screen / phone.

> The values below (slot codes, ticket numbers, amounts) are what the app produces right after
> `reset-demo.sql`. If you rehearse, reset again afterwards.

| # | Who | Action (exactly what to click / type) | What the audience sees | What to say |
|---|---|---|---|---|
| 1 | Member 2 | Open **Dashboard**. | 8 KPI cards: 60 slots, 10 occupied, 49 available, 16.7 % occupancy, 124 served, total revenue, today's revenue; doughnut, floor-wise stacked bar, parked-by-type pie; recent activity. | "ParkSmart manages a 3-floor facility. Everything here is computed live from MySQL with aggregate SQL queries — nothing is hard-coded." |
| 2 | Member 2 | Click **Parking Layout**. Show *All floors*, then click the tabs **Ground Floor**, **First Floor**, **Second Floor**. | Colour-coded tiles: green available, red occupied (with registration), grey striped maintenance (F3-S05). S/M/L badges. Per-floor bar. | "Each floor has 8 small, 8 medium and 4 large slots. Red tiles show which vehicle is parked." Click a red tile → modal with vehicle and ticket → close. Click F3-S05 → "Return to service" option (don't click). |
| 3 | Member 1 | Click **Vehicle Entry**. Type registration **`pb 11 ab 1234`** (lower case with spaces), choose **Bike**, name **`Simran Kaur`**, click **Allocate slot & issue ticket**. | Ticket page with green banner **"Allocated F1-S01 · Ground Floor · SMALL"**, ticket code (PS-000135). Registration shown as **PB11AB1234**. | "The input was normalised and validated. The allocation algorithm picks the smallest compatible slot size, then the lowest floor, then the lowest slot number — a single O(n) pass. A bike takes a SMALL slot so medium and large stay free for cars and trucks." |
| 4 | Member 1 | Click **Next entry**. Type **`CH01CA5678`**, choose **Car**, submit. | **"Allocated F1-S09 · Ground Floor · MEDIUM"** (PS-000136). | "A car can never take a small slot; it gets the first free medium slot. If all medium slots were full it would fall back to large." |
| 5 | Member 2 | On the ticket page click **Print ticket** (show the print preview, then cancel). | Clean ticket without sidebar/buttons. | "`@media print` CSS hides navigation, so the operator can hand this to the driver." |
| 6 | Member 1 | Go to **Vehicle Entry** again, type **`PB11AB1234`**, choose **Bike**, submit. | Red alert: "Vehicle PB11AB1234 is already parked at F1-S01 (ticket PS-000135 …)". Form keeps the value. | "Business rule: one active ticket per vehicle. It is checked in Java *and* enforced by a unique key on a generated column in MySQL, so even a bug or a double click cannot break it." |
| 7 | Member 1 | (Optional, 10 s) type **`XYZ12`**, submit. | "'XYZ12' is not a valid Indian registration number…" | "Server-side validation is authoritative; the HTML pattern is only a hint." |
| 8 | Member 2 | Click **Dashboard**. | Occupied 12, available 47, occupancy 20 %; recent activity shows the two new tickets at the top. | "The dashboard reflects the two entries immediately." |
| 9 | Member 3 | Click **Vehicle Exit**. Type **`PS-000125`**, press **Find vehicle**. | Ticket of car **RJ41VA4922** at **F1-S14**, billing breakdown: entry ≈ 2 h 40 min ago, **3 billed hours × ₹40 = ₹120.00**. | "Billing rule: every started hour is charged, minimum one hour. 2 h 42 min becomes 3 hours. The bill is computed by BillingService — the only fee logic in the code." |
| 10 | Member 3 | Choose **Cash**, type **`50`**, click **Confirm payment**. | Red error: "Cash received (₹50.00) is less than the amount due (₹120.00)." | "Payments are simulated but validated; nothing is saved when validation fails — the transaction is rolled back." |
| 11 | Member 3 | Choose **UPI**, type **`412345678901`**, click **Confirm payment**. | Receipt RCPT-…, total **₹120.00**, method UPI, reference. | "Checkout runs in one transaction: lock the ticket row, recompute the amount on the server, insert the payment, close the ticket, free the slot — all or nothing. The amount from the browser is never trusted." |
| 12 | Member 3 | Press the browser **Back** button and click **Confirm payment** again (or search PS-000125 again). | "Ticket PS-000125 was already checked out on …" with a link to the receipt. | "Duplicate payment is impossible: the ticket is no longer ACTIVE and `payments.ticket_id` is UNIQUE." |
| 13 | Member 2 | Click **Parking Layout** → Ground Floor. | **F1-S14 is green again**; F1-S01 and F1-S09 are red with the new vehicles. | "The slot status changed in the same transaction as the ticket." |
| 14 | Member 2 → 3 | Click **Records**: show tabs *All / Active / Completed*, filter **Vehicle type = Car**, **Status = Completed**, Apply; then open **Reports**. | Paginated history with status badges and live durations; reports: vehicles served, total revenue, average stay, busiest floor, 7-day revenue line, type pie, floor occupancy, revenue-by-type table. | "Records use a dynamic, fully parameterised WHERE clause and LIMIT/OFFSET pagination. Reports are GROUP BY queries; days without revenue are zero-filled in Java." |

## If something goes wrong

| Problem | Recovery |
|---|---|
| "Database unavailable" page | MySQL stopped — start it and reload. (You can even present this as the error-handling feature.) |
| Slot codes/amounts differ from the script | You rehearsed without resetting. Re-run `reset-demo.sql`; or just read the values from the screen — the explanation is the same. |
| PS-000125 shows 4 hours / ₹160 | More than ~15 min passed since the reset; the bill is still correct — explain the rule with the numbers shown. |
| Browser shows an old page after reset | Press Ctrl+F5. |
