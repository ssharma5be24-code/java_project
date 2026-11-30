#!/usr/bin/env python3
"""
Generates database/demo-seed.sql and database/reset-demo.sql for ParkSmart.

The generated data is SAMPLE DATA for demonstrations only. All times are
expressed relative to NOW() at the moment the SQL is executed, so the
history is always "the last 14 days".

Billing rule (must match BillingService.java):
    billed_hours = max(1, ceil(duration_seconds / 3600))
    amount       = hourly_rate * billed_hours

Usage (from the project root):
    python3 database/tools/generate_demo_seed.py
"""
import math
import random
from pathlib import Path

random.seed(553)  # deterministic output (UCS553)

ROOT = Path(__file__).resolve().parents[2]
DB = ROOT / "database"

RATES = {"BIKE": 20, "CAR": 40, "TRUCK": 70}
COMPATIBLE = {"BIKE": ["SMALL", "MEDIUM", "LARGE"], "CAR": ["MEDIUM", "LARGE"], "TRUCK": ["LARGE"]}

# Must match seed.sql: 3 floors x (8 SMALL, 8 MEDIUM, 4 LARGE)
SLOTS = []
slot_id = 0
for floor in (1, 2, 3):
    for n in range(1, 21):
        slot_id += 1
        stype = "SMALL" if n <= 8 else "MEDIUM" if n <= 16 else "LARGE"
        SLOTS.append({"id": slot_id, "code": f"F{floor}-S{n:02d}", "floor": floor, "num": n, "type": stype})

STATES = ["PB", "PB", "PB", "PB", "CH", "HR", "HR", "DL", "HP", "RJ", "UP", "UK", "JK"]
LETTERS = "ABCDEFGHJKLMNPRSTUVWXYZ"
NAMES = ["Aarav Sharma", "Simran Kaur", "Rohit Verma", "Ananya Gupta", "Harpreet Singh", "Ishita Mehta",
         "Karan Malhotra", "Neha Bansal", "Gurpreet Gill", "Vikram Chauhan", "Priya Arora", "Manpreet Sandhu",
         "Arjun Kapoor", "Sneha Joshi", "Rajat Sood", "Pooja Rana", "Amandeep Dhillon", "Rahul Yadav",
         "Kavya Nair", "Siddharth Jain", "Jasleen Bedi", "Deepak Thakur", "Ritika Saini", "Mohit Goyal"]


def make_reg(used):
    while True:
        if random.random() < 0.05:   # occasional Bharat-series plate
            reg = f"{random.randint(21, 25)}BH{random.randint(1000, 9999)}{random.choice(LETTERS)}{random.choice(LETTERS)}"
        else:
            st = random.choice(STATES)
            district = random.randint(1, 70) if st not in ("CH",) else random.randint(1, 4)
            series = "".join(random.choice(LETTERS) for _ in range(random.choice([1, 2, 2, 2])))
            reg = f"{st}{district:02d}{series}{random.randint(1, 9999):04d}"
        if reg not in used:
            used.add(reg)
            return reg


used = set()
vehicles = []
for i in range(70):
    vtype = random.choices(["BIKE", "CAR", "TRUCK"], weights=[35, 50, 15])[0]
    name = random.choice(NAMES) if random.random() < 0.6 else None
    vehicles.append({"id": i + 1, "reg": make_reg(used), "type": vtype, "name": name})

# Timeline in minutes BEFORE now. slot_free_at[slot] = earliest (largest "minutes ago") time
# the slot becomes free going forward; we generate chronologically from 14 days ago to now.
DAY = 24 * 60
slot_busy_until = {s["id"]: 14 * DAY + 60 for s in SLOTS}   # "minutes ago" value; smaller = later
vehicle_busy_until = {v["id"]: 14 * DAY + 60 for v in vehicles}

ACTIVE_COUNT = 10
active_vehicles = random.sample([v for v in vehicles], ACTIVE_COUNT)
active_ids = {v["id"] for v in active_vehicles}

tickets = []
target_completed = 120
# Spread entry times over the last 14 days, between 07:00-22:00 equivalent offsets (simple: random)
entries = sorted((random.randint(90, 14 * DAY - 60) for _ in range(target_completed + 4)), reverse=True)
for entry_ago in entries:
    duration = random.choice([random.randint(5, 59), random.randint(60, 180), random.randint(120, 300),
                              random.randint(30, 150), random.randint(300, 600)])
    exit_ago = entry_ago - duration
    if exit_ago < 20:          # historical visits ended at least 20 minutes ago
        continue
    v = random.choice([x for x in vehicles if vehicle_busy_until[x["id"]] >= entry_ago])
    candidates = [s for s in SLOTS if s["type"] in COMPATIBLE[v["type"]] and slot_busy_until[s["id"]] >= entry_ago]
    if not candidates:
        continue
    # best-fit like the application: smallest compatible type, then lowest floor/slot
    rank = {t: i for i, t in enumerate(COMPATIBLE[v["type"]])}
    s = min(candidates, key=lambda x: (rank[x["type"]], x["floor"], x["num"]))
    slot_busy_until[s["id"]] = exit_ago
    vehicle_busy_until[v["id"]] = exit_ago
    hours = max(1, math.ceil(duration * 60 / 3600))
    rate = RATES[v["type"]]
    tickets.append({"vehicle": v, "slot": s, "entry": entry_ago, "exit": exit_ago,
                    "hours": hours, "rate": rate, "amount": rate * hours})

# Active tickets: entered within the last 3 hours, still parked.
active = []
for v in active_vehicles:
    entry_ago = random.randint(10, 175)
    rank = {t: i for i, t in enumerate(COMPATIBLE[v["type"]])}
    taken = {a["slot"]["id"] for a in active}
    candidates = [s for s in SLOTS if s["type"] in COMPATIBLE[v["type"]] and s["id"] not in taken
                  and slot_busy_until[s["id"]] >= entry_ago]
    # spread active cars across floors for a nicer layout demo
    random.shuffle(candidates)
    s = sorted(candidates, key=lambda x: rank[x["type"]])[0]
    active.append({"vehicle": v, "slot": s, "entry": entry_ago})


def ts(ago):
    return f"@now - INTERVAL {ago} MINUTE"


def q(x):
    return "NULL" if x is None else "'" + x.replace("'", "''") + "'"


out = []
out.append("""-- =====================================================================
-- ParkSmart demo-seed.sql : SAMPLE DATA FOR DEMONSTRATION ONLY.
-- Generated by database/tools/generate_demo_seed.py (do not edit by hand).
--
-- Contains ~2 weeks of COMPLETED parking history (tickets + payments) and
-- a few ACTIVE tickets whose slots are marked OCCUPIED. All timestamps are
-- relative to NOW(), so the history is always "recent".
-- Amounts follow the real billing rule: max(1, ceil(hours)) x hourly rate.
--
-- Run after schema.sql and seed.sql:
--   mysql -u root -p parksmart < database/demo-seed.sql
-- =====================================================================

USE parksmart;
-- Timestamps are IST, same as the application clock (Asia/Kolkata).
SET time_zone = '+05:30';
SET @now = NOW();
""")
out.append("INSERT INTO vehicles (vehicle_id, registration_number, vehicle_type, customer_name, created_at) VALUES")
first_seen = {}
for t in tickets:
    first_seen.setdefault(t["vehicle"]["id"], t["entry"])
for a in active:
    first_seen.setdefault(a["vehicle"]["id"], a["entry"])
rows = []
for v in vehicles:
    created = first_seen.get(v["id"], 14 * DAY + 120)
    rows.append(f"    ({v['id']}, '{v['reg']}', '{v['type']}', {q(v['name'])}, {ts(created + 1)})")
out.append(",\n".join(rows) + ";\n")

out.append("-- Completed (historical) tickets")
out.append("INSERT INTO parking_tickets (ticket_id, vehicle_id, slot_id, entry_time, exit_time, ticket_status, billed_hours, hourly_rate, total_amount) VALUES")
rows = []
tickets.sort(key=lambda t: -t["entry"])
for i, t in enumerate(tickets, start=1):
    t["id"] = i
    rows.append(f"    ({i}, {t['vehicle']['id']}, {t['slot']['id']}, {ts(t['entry'])}, {ts(t['exit'])}, 'COMPLETED', "
                f"{t['hours']}, {t['rate']:.2f}, {t['amount']:.2f})")
out.append(",\n".join(rows) + ";\n")

out.append("-- Payments for every completed ticket (one per ticket)")
out.append("INSERT INTO payments (ticket_id, amount, payment_method, payment_reference, payment_time, payment_status) VALUES")
rows = []
for t in tickets:
    method = random.choices(["CASH", "UPI", "CARD"], weights=[30, 55, 15])[0]
    if method == "CASH":
        tendered = next(n for n in (50, 100, 200, 500, 1000, 2000) if n >= t["amount"])
        ref = f"Tendered ₹{tendered:.2f}, change ₹{tendered - t['amount']:.2f}"
    elif method == "UPI":
        ref = f"{random.randint(400000000000, 699999999999)}"
    else:
        ref = f"Card ending {random.randint(0, 9999):04d}"
    rows.append(f"    ({t['id']}, {t['amount']:.2f}, '{method}', {q(ref)}, {ts(t['exit'])}, 'SUCCESS')")
out.append(",\n".join(rows) + ";\n")

out.append("-- Vehicles currently parked (ACTIVE tickets)")
out.append("INSERT INTO parking_tickets (ticket_id, vehicle_id, slot_id, entry_time, ticket_status) VALUES")
rows = []
for i, a in enumerate(sorted(active, key=lambda a: -a["entry"]), start=len(tickets) + 1):
    rows.append(f"    ({i}, {a['vehicle']['id']}, {a['slot']['id']}, {ts(a['entry'])}, 'ACTIVE')")
out.append(",\n".join(rows) + ";\n")

ids = ", ".join(str(a["slot"]["id"]) for a in active)
out.append("-- Keep the denormalised slot status in sync with the ACTIVE tickets")
out.append(f"UPDATE parking_slots SET status = 'OCCUPIED' WHERE slot_id IN ({ids});\n")
out.append("-- One slot under maintenance, to demonstrate the MAINTENANCE state")
maint = next(s for s in SLOTS if s["code"] == "F3-S05")
out.append(f"UPDATE parking_slots SET status = 'MAINTENANCE' WHERE slot_code = '{maint['code']}' AND status = 'AVAILABLE';\n")

demo = "\n".join(out)
(DB / "demo-seed.sql").write_text(demo, encoding="utf-8")

schema = (DB / "schema.sql").read_text(encoding="utf-8")
seed = (DB / "seed.sql").read_text(encoding="utf-8")
reset = ("-- =====================================================================\n"
         "-- ParkSmart reset-demo.sql : schema + seed + demo data in one go.\n"
         "-- Generated by database/tools/generate_demo_seed.py (do not edit by hand).\n"
         "--   mysql -u root -p < database/reset-demo.sql\n"
         "-- WARNING: drops the parksmart database.\n"
         "-- =====================================================================\n\n"
         + schema + "\n\n" + seed + "\n\n" + demo)
(DB / "reset-demo.sql").write_text(reset, encoding="utf-8")

print(f"completed tickets: {len(tickets)}, active: {len(active)}, vehicles: {len(vehicles)}, "
      f"revenue: {sum(t['amount'] for t in tickets)}")
