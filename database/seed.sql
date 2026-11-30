-- =====================================================================
-- ParkSmart seed.sql : master data (floors, slots, rates).
-- Run after schema.sql:  mysql -u root -p parksmart < database/seed.sql
--
-- To change the layout, edit ONLY the variables below:
--   each floor gets @small_slots SMALL, then @medium_slots MEDIUM,
--   then @large_slots LARGE slots, numbered 1..N.
-- =====================================================================

USE parksmart;

SET @small_slots  = 8;    -- slots  1..8  -> SMALL
SET @medium_slots = 8;    -- slots  9..16 -> MEDIUM
SET @large_slots  = 4;    -- slots 17..20 -> LARGE

INSERT INTO parking_floors (floor_number, floor_name) VALUES
    (1, 'Ground Floor'),
    (2, 'First Floor'),
    (3, 'Second Floor');

-- Generate slot numbers 1..total with a recursive CTE, cross join with floors.
INSERT INTO parking_slots (slot_code, floor_id, slot_number, slot_type, status)
WITH RECURSIVE nums (n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM nums WHERE n < @small_slots + @medium_slots + @large_slots
)
SELECT CONCAT('F', f.floor_number, '-S', LPAD(nums.n, 2, '0')) AS slot_code,
       f.floor_id,
       nums.n,
       CASE
           WHEN nums.n <= @small_slots                 THEN 'SMALL'
           WHEN nums.n <= @small_slots + @medium_slots THEN 'MEDIUM'
           ELSE 'LARGE'
       END,
       'AVAILABLE'
FROM parking_floors f
CROSS JOIN nums
ORDER BY f.floor_number, nums.n;

INSERT INTO parking_rates (vehicle_type, hourly_rate, updated_at) VALUES
    ('BIKE',  20.00, NOW()),
    ('CAR',   40.00, NOW()),
    ('TRUCK', 70.00, NOW());
