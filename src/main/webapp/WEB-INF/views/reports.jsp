<%@ include file="common/header.jspf" %>

<div class="row g-3 mb-3">
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-blue"><i class="bi bi-people"></i></div>
        <div><div class="kpi-label">Vehicles Served</div><div class="kpi-value" id="repServed"><c:out value="${summary.vehiclesServed}" /></div><div class="kpi-hint">completed visits</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-green"><i class="bi bi-currency-rupee"></i></div>
        <div><div class="kpi-label">Total Revenue</div><div class="kpi-value" id="repRevenue"><c:out value="${summary.totalRevenueText}" /></div><div class="kpi-hint">all payments</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-amber"><i class="bi bi-hourglass-split"></i></div>
        <div><div class="kpi-label">Average Stay</div><div class="kpi-value" id="repAvg"><c:out value="${summary.averageStayText}" /></div><div class="kpi-hint">per completed visit</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-navy"><i class="bi bi-trophy"></i></div>
        <div><div class="kpi-label">Busiest Floor</div><div class="kpi-value fs-5 mt-1" id="repBusiest"><c:out value="${summary.busiestFloorName}" /></div><div class="kpi-hint"><c:out value="${summary.busiestFloorTickets}" /> vehicles served</div></div>
    </div></div>
</div>

<div class="row g-3 mb-3">
    <div class="col-lg-8"><div class="card-x h-100">
        <div class="card-head"><h2>Daily Revenue</h2><span class="card-sub">last 7 days</span></div>
        <div class="card-body-x"><div class="chart-box tall"><canvas id="revenueChart" aria-label="Daily revenue line chart"></canvas></div></div>
    </div></div>
    <div class="col-lg-4"><div class="card-x h-100">
        <div class="card-head"><h2>Vehicle Type Distribution</h2><span class="card-sub">vehicles served</span></div>
        <div class="card-body-x"><div class="chart-box tall"><canvas id="servedTypeChart" aria-label="Vehicle type distribution"></canvas></div></div>
    </div></div>
</div>

<div class="row g-3">
    <div class="col-lg-6"><div class="card-x h-100">
        <div class="card-head"><h2>Current Floor Occupancy</h2></div>
        <div class="card-body-x"><div class="chart-box"><canvas id="floorOccChart" aria-label="Floor occupancy bar chart"></canvas></div></div>
    </div></div>
    <div class="col-lg-6"><div class="card-x h-100">
        <div class="card-head"><h2>Revenue by Vehicle Type</h2></div>
        <div class="table-responsive">
            <table class="table table-x" id="revenueByType">
                <thead><tr><th>Vehicle type</th><th class="text-end">Rate / hour</th><th class="text-end">Visits</th><th class="text-end">Revenue</th></tr></thead>
                <tbody>
                <c:set var="sumVisits" value="0" />
                <c:forEach var="s" items="${served}">
                    <tr>
                        <td><c:out value="${s.label}" /></td>
                        <td class="text-end">₹<fmt:formatNumber value="${rates[s.key]}" minFractionDigits="2" /></td>
                        <td class="text-end"><c:out value="${s.count}" /></td>
                        <td class="text-end fw-semibold"><c:out value="${s.revenueText}" /></td>
                    </tr>
                    <c:set var="sumVisits" value="${sumVisits + s.count}" />
                </c:forEach>
                </tbody>
                <tfoot><tr class="fw-bold"><td>Total</td><td></td><td class="text-end"><c:out value="${sumVisits}" /></td><td class="text-end"><c:out value="${summary.totalRevenueText}" /></td></tr></tfoot>
            </table>
        </div>
        <div class="px-3 pb-3 small text-secondary">Daily figures: <c:forEach var="d" items="${daily}" varStatus="st"><c:out value="${d.label}" /> <c:out value="${d.amountText}" /><c:if test="${!st.last}"> &middot; </c:if></c:forEach></div>
    </div></div>
</div>

<script type="application/json" id="chart-data">${chartJson}</script>

<%@ include file="common/footer.jspf" %>
