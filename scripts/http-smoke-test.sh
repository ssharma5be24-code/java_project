#!/usr/bin/env bash
# =====================================================================
# ParkSmart end-to-end HTTP test (real requests against a deployed WAR).
#
#   1. mysql -u root -p < database/reset-demo.sql   (fresh demo data)
#   2. deploy target/ParkSmart.war to Tomcat and start it
#   3. bash scripts/http-smoke-test.sh [base-url]
#
# Each check prints PASS/FAIL; the exit code is the number of failures.
# Registration numbers used here are NOT in the demo data.
# =====================================================================
BASE="${1:-http://localhost:8080/ParkSmart}"
JAR="$(mktemp)"
BODY="$(mktemp)"
PASS=0
FAIL=0
trap 'rm -f "$JAR" "$BODY"' EXIT

check() { # check <id> <description> <condition-result 0/1>
    if [ "$3" -eq 0 ]; then PASS=$((PASS + 1)); echo "PASS  $1  $2"; else FAIL=$((FAIL + 1)); echo "FAIL  $1  $2"; fi
}
get() {  # get <path>  -> sets CODE, body in $BODY
    CODE=$(curl -s -b "$JAR" -c "$JAR" -o "$BODY" -w '%{http_code}' "$BASE$1")
}
post() { # post <path> <curl --data-urlencode args...> -> sets CODE, LOCATION
    local path="$1"; shift
    local out
    out=$(curl -s -b "$JAR" -c "$JAR" -o "$BODY" -w '%{http_code} %{redirect_url}' "$@" "$BASE$path")
    CODE="${out%% *}"; LOCATION="${out#* }"
}
has() { grep -q -- "$1" "$BODY"; echo $?; }
kpi() { get /dashboard; grep -o "id=\"$1\">[^<]*" "$BODY" | sed 's/.*>//'; }

echo "Testing $BASE"

# ------------------------------------------------------------------ pages
for p in /dashboard /layout /entry /exit /records /reports; do
    get "$p"; check "H-PAGE" "GET $p returns 200" $([ "$CODE" = 200 ]; echo $?)
done
get /; check "H-ROOT" "GET / redirects (302)" $([ "$CODE" = 302 ]; echo $?)

OCC_BEFORE=$(kpi kpiOccupied)
SERVED_BEFORE=$(kpi kpiServed)

# ------------------------------------------------------------------ entry
post /entry --data-urlencode "registrationNumber=pb 11-bk 1001" --data-urlencode vehicleType=BIKE --data-urlencode "customerName=Demo Rider"
check "H-E01" "bike entry redirects to ticket (PRG 302)" $([ "$CODE" = 302 ] && [[ "$LOCATION" == *"/ticket?id="* ]]; echo $?)
BIKE_ID=$(echo "$LOCATION" | sed -n 's/.*id=\([0-9]*\).*/\1/p')
get "/ticket?id=$BIKE_ID&new=1"
check "H-E04" "flash message shown once on the page after the redirect" $(has "Ticket PS-")
check "H-E02" "bike allocated SMALL slot (best fit)" $(grep -q "Allocated F[0-9]-S0[1-8] \&middot; .* \&middot; SMALL" "$BODY"; echo $?)
check "H-E03" "registration normalised to PB11BK1001" $(has "PB11BK1001")
get "/dashboard"
check "H-E05" "flash message gone on next page" $([ "$(has 'Ticket PS-')" = 1 ]; echo $?)

post /entry --data-urlencode registrationNumber=CH01CR2002 --data-urlencode vehicleType=CAR
CAR_ID=$(echo "$LOCATION" | sed -n 's/.*id=\([0-9]*\).*/\1/p')
get "/ticket?id=$CAR_ID&new=1"
check "H-E06" "car allocated MEDIUM slot" $(grep -q "Allocated F[0-9]-S\(09\|1[0-6]\) \&middot; .* \&middot; MEDIUM" "$BODY"; echo $?)

post /entry --data-urlencode registrationNumber=HR55TR3003 --data-urlencode vehicleType=TRUCK
TRUCK_ID=$(echo "$LOCATION" | sed -n 's/.*id=\([0-9]*\).*/\1/p')
get "/ticket?id=$TRUCK_ID&new=1"
check "H-E07" "truck allocated LARGE slot" $(grep -q "Allocated F[0-9]-S\(1[7-9]\|20\) \&middot; .* \&middot; LARGE" "$BODY"; echo $?)

post /entry --data-urlencode registrationNumber=PB11BK1001 --data-urlencode vehicleType=BIKE
check "H-E08" "duplicate active vehicle rejected (400, message)" $([ "$CODE" = 400 ] && grep -q "already parked" "$BODY"; echo $?)
check "H-E09" "form re-rendered with previous value" $(has 'value="PB11BK1001"')

post /entry --data-urlencode registrationNumber=ABC123 --data-urlencode vehicleType=CAR
check "H-E10" "invalid registration rejected" $([ "$CODE" = 400 ] && grep -q "not a valid Indian registration" "$BODY"; echo $?)
post /entry --data-urlencode registrationNumber= --data-urlencode vehicleType=CAR
check "H-E11" "empty registration rejected" $(has "Registration number is required")
post /entry --data-urlencode registrationNumber=PB11ZZ4004 --data-urlencode vehicleType=BUS
check "H-E12" "invalid vehicle type rejected" $(has "Unknown vehicle type")
post /entry --data-urlencode registrationNumber=PB11ZZ4005
check "H-E13" "missing vehicle type rejected" $(has "Please select a vehicle type")
post /entry --data-urlencode registrationNumber=CH01CR2002 --data-urlencode vehicleType=TRUCK
check "H-E14" "registration known as another type rejected" $(has "already registered as a CAR")

post /entry --data-urlencode registrationNumber=DL3C5005 --data-urlencode vehicleType=CAR --data-urlencode "customerName=<script>alert(1)</script>"
XSS_ID=$(echo "$LOCATION" | sed -n 's/.*id=\([0-9]*\).*/\1/p')
get "/ticket?id=$XSS_ID"
check "H-E15" "customer name HTML-escaped (XSS)" $(grep -q "&lt;script&gt;alert(1)&lt;/script&gt;" "$BODY" && ! grep -q "<script>alert(1)" "$BODY"; echo $?)

OCC_AFTER=$(kpi kpiOccupied)
check "H-D01" "dashboard occupied count increased by 4 ($OCC_BEFORE -> $OCC_AFTER)" $([ "$OCC_AFTER" -eq $((OCC_BEFORE + 4)) ]; echo $?)

# ------------------------------------------------------------------ exit + payment
get "/exit?q=PS-$(printf '%06d' "$BIKE_ID")"
check "H-X01" "exit lookup by ticket code shows bill (₹20.00 minimum 1 h)" $(grep -q 'id="billTotal">₹20.00' "$BODY"; echo $?)
get "/exit?q=ch01-cr-2002"
check "H-X02" "exit lookup by registration (normalised)" $(grep -q 'id="billTotal">₹40.00' "$BODY"; echo $?)
get "/exit?q=PS-999999"
check "H-X03" "unknown ticket code -> friendly message" $(has "No ticket PS-999999 was found")
get "/exit?q=PB99QQ9999"
check "H-X04" "registration without active ticket -> message" $(has "No parked vehicle with registration PB99QQ9999")

post /checkout --data-urlencode ticketId="$BIKE_ID" --data-urlencode paymentMethod=CASH --data-urlencode amountTendered=10
check "H-P01" "cash less than due rejected" $([ "$CODE" = 400 ] && grep -q "less than the amount due" "$BODY"; echo $?)
post /checkout --data-urlencode ticketId="$BIKE_ID" --data-urlencode paymentMethod=CASH --data-urlencode amountTendered=100 --data-urlencode amount=0.01
check "H-P02" "cash payment succeeds -> receipt (PRG)" $([ "$CODE" = 302 ] && [[ "$LOCATION" == *"/receipt?id=$BIKE_ID"* ]]; echo $?)
get "/receipt?id=$BIKE_ID"
check "H-P03" "receipt shows server-computed amount & change (form amount ignored)" $(grep -q 'id="receiptTotal">₹20.00' "$BODY" && grep -q "change ₹80.00" "$BODY"; echo $?)
post /checkout --data-urlencode ticketId="$BIKE_ID" --data-urlencode paymentMethod=CASH --data-urlencode amountTendered=100
check "H-P04" "duplicate checkout (re-POST) rejected" $([ "$CODE" = 400 ] && grep -q "already checked out" "$BODY"; echo $?)

post /checkout --data-urlencode ticketId="$CAR_ID" --data-urlencode paymentMethod=UPI --data-urlencode paymentReference=12-34
check "H-P05" "invalid UPI reference rejected" $(has "UPI reference must be 8 to 35")
post /checkout --data-urlencode ticketId="$CAR_ID" --data-urlencode paymentMethod=UPI --data-urlencode paymentReference=412345678901
check "H-P06" "UPI payment succeeds" $([ "$CODE" = 302 ]; echo $?)

post /checkout --data-urlencode ticketId="$TRUCK_ID" --data-urlencode paymentMethod=CARD --data-urlencode paymentReference=4111111111111111
check "H-P07" "full card number rejected" $(has "last 4 digits")
post /checkout --data-urlencode ticketId="$TRUCK_ID" --data-urlencode paymentMethod=CARD --data-urlencode paymentReference=4242
check "H-P08" "card payment succeeds" $([ "$CODE" = 302 ]; echo $?)
get "/receipt?id=$TRUCK_ID"
check "H-P09" "card receipt stores only last four" $(has "Card ending 4242")
post /checkout --data-urlencode ticketId="$XSS_ID" --data-urlencode paymentMethod=BITCOIN
check "H-P10" "unknown payment method rejected" $(has "Unknown payment method")
post /checkout --data-urlencode ticketId=abc --data-urlencode paymentMethod=CASH
check "H-P11" "invalid ticket id on checkout -> 400" $([ "$CODE" = 400 ]; echo $?)

SERVED_AFTER=$(kpi kpiServed)
check "H-D02" "vehicles served increased by 3 ($SERVED_BEFORE -> $SERVED_AFTER)" $([ "$SERVED_AFTER" -eq $((SERVED_BEFORE + 3)) ]; echo $?)
check "H-D03" "occupied back to before + 1" $([ "$(kpi kpiOccupied)" -eq $((OCC_BEFORE + 1)) ]; echo $?)

# ------------------------------------------------------------------ layout & maintenance
get /layout
SLOT_ID=$(tr '\n' ' ' < "$BODY" | grep -o 'class="slot available"[^>]*data-id="[0-9]*"' | head -1 | sed 's/.*data-id="\([0-9]*\)"/\1/')
post /slots/maintenance --data-urlencode slotId="$SLOT_ID" --data-urlencode action=enable
get /layout
check "H-L01" "slot put under maintenance (flash)" $(has "under maintenance and will not be allocated")
post /slots/maintenance --data-urlencode slotId="$SLOT_ID" --data-urlencode action=disable
get /layout
check "H-L02" "slot returned to service" $(has "back in service")
OCC_SLOT=$(tr '\n' ' ' < "$BODY" | grep -o 'class="slot occupied"[^>]*data-id="[0-9]*"'  | head -1 | sed 's/.*data-id="\([0-9]*\)"/\1/')
post /slots/maintenance --data-urlencode slotId="$OCC_SLOT" --data-urlencode action=enable
get /layout
check "H-L03" "maintenance on occupied slot refused" $(has "is occupied. Check the vehicle out")

# ------------------------------------------------------------------ records
get "/records?reg=PB11BK"
check "H-R01" "records filter by registration" $(grep -q "PB11BK1001" "$BODY" && grep -q "Showing 1\&ndash;1 of 1" "$BODY"; echo $?)
get "/records?ticket=PS-$(printf '%06d' "$CAR_ID")"
check "H-R02" "records filter by ticket code" $(has "Showing 1\&ndash;1 of 1")
get "/records?type=TRUCK&status=COMPLETED"
check "H-R03" "records filter by type + status" $(has "HR55TR3003")
get "/records?status=ACTIVE"
check "H-R04" "active tab shows live duration" $(has "data-elapsed=")
get "/records?from=2000-01-01&to=2000-01-02"
check "H-R05" "date filter with no match -> empty state" $(has "No records match these filters")
get "/records?from=not-a-date&ticket=xyz"
check "H-R06" "bad filter values -> warnings, page still 200" $([ "$CODE" = 200 ] && grep -q "was ignored" "$BODY"; echo $?)
get "/records?page=2"
check "H-R07" "pagination page 2" $(has "Page 2 of")

# ------------------------------------------------------------------ errors & encoding
get "/ticket?id=999999"
check "H-ER1" "unknown ticket -> 404 friendly page" $([ "$CODE" = 404 ] && grep -q "Ticket not found" "$BODY"; echo $?)
get "/does-not-exist"
check "H-ER2" "unknown URL -> 404 friendly page" $([ "$CODE" = 404 ] && grep -q "Page not found" "$BODY"; echo $?)
get "/WEB-INF/views/dashboard.jsp"
check "H-ER3" "JSPs not directly accessible" $([ "$CODE" = 404 ]; echo $?)
get "/reports"
check "H-ER4" "UTF-8 rupee sign rendered" $(has "₹")
check "H-ER5" "no stack traces in any page" $([ "$(grep -c -i 'Exception\|at com.parksmart' "$BODY")" = 0 ]; echo $?)

echo "------------------------------------------------------------"
echo "HTTP smoke test: $PASS passed, $FAIL failed"
exit "$FAIL"
