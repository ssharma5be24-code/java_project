<%@ include file="common/header.jspf" %>

<div class="d-flex flex-wrap gap-2 justify-content-between align-items-center mb-3">
    <div class="text-secondary">Live overview of the facility &mdash; <c:out value="${stats.totalSlots}" /> slots on <c:out value="${fn:length(floors)}" /> floors.</div>
    <div class="d-flex gap-2">
        <a class="btn btn-primary" href="${ctx}/entry"><i class="bi bi-box-arrow-in-right me-1"></i>Vehicle Entry</a>
        <a class="btn btn-outline-dark" href="${ctx}/exit"><i class="bi bi-box-arrow-right me-1"></i>Vehicle Exit</a>
    </div>
</div>

<%-- 8 KPI cards --%>
<div class="row g-3 mb-3">
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-navy"><i class="bi bi-p-square"></i></div>
        <div><div class="kpi-label">Total Slots</div><div class="kpi-value" id="kpiTotal"><c:out value="${stats.totalSlots}" /></div>
            <div class="kpi-hint"><c:out value="${stats.maintenanceSlots}" /> under maintenance</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-red"><i class="bi bi-car-front-fill"></i></div>
        <div><div class="kpi-label">Occupied</div><div class="kpi-value" id="kpiOccupied"><c:out value="${stats.occupiedSlots}" /></div>
            <div class="kpi-hint">slots in use</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-green"><i class="bi bi-check2-square"></i></div>
        <div><div class="kpi-label">Available</div><div class="kpi-value" id="kpiAvailable"><c:out value="${stats.availableSlots}" /></div>
            <div class="kpi-hint">ready for allocation</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-amber"><i class="bi bi-speedometer2"></i></div>
        <div><div class="kpi-label">Occupancy</div><div class="kpi-value" id="kpiOccupancy"><fmt:formatNumber value="${stats.occupancyPercent}" maxFractionDigits="1" />%</div>
            <div class="progress mt-1" style="height:6px;width:120px;max-width:100%" role="progressbar" aria-label="Occupancy">
                <div class="progress-bar bg-warning" style="width:${stats.occupancyPercent}%"></div></div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-blue"><i class="bi bi-geo-alt"></i></div>
        <div><div class="kpi-label">Parked Now</div><div class="kpi-value" id="kpiParked"><c:out value="${stats.parkedNow}" /></div>
            <div class="kpi-hint"><c:out value="${stats.todayVehicles}" /> entries today</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-grey"><i class="bi bi-people"></i></div>
        <div><div class="kpi-label">Vehicles Served</div><div class="kpi-value" id="kpiServed"><c:out value="${stats.vehiclesServed}" /></div>
            <div class="kpi-hint">completed visits</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-green"><i class="bi bi-wallet2"></i></div>
        <div><div class="kpi-label">Total Revenue</div><div class="kpi-value" id="kpiRevenue"><c:out value="${stats.totalRevenueText}" /></div>
            <div class="kpi-hint">all time</div></div>
    </div></div>
    <div class="col-6 col-xl-3"><div class="card-x kpi">
        <div class="kpi-icon tone-blue"><i class="bi bi-calendar-check"></i></div>
        <div><div class="kpi-label">Today's Revenue</div><div class="kpi-value" id="kpiToday"><c:out value="${stats.todayRevenueText}" /></div>
            <div class="kpi-hint">payments since midnight</div></div>
    </div></div>
</div>

<div class="row g-3 mb-3">
    <div class="col-lg-4"><div class="card-x h-100">
        <div class="card-head"><h2>Overall Occupancy</h2><span class="card-sub">all floors</span></div>
        <div class="card-body-x"><div class="chart-box"><canvas id="occupancyChart" aria-label="Occupancy doughnut chart"></canvas></div></div>
    </div></div>
    <div class="col-lg-5"><div class="card-x h-100">
        <div class="card-head"><h2>Floor-wise Status</h2><a class="small" href="${ctx}/layout">View layout <i class="bi bi-arrow-right"></i></a></div>
        <div class="card-body-x"><div class="chart-box"><canvas id="floorChart" aria-label="Floor-wise stacked bar chart"></canvas></div></div>
    </div></div>
    <div class="col-lg-3"><div class="card-x h-100">
        <div class="card-head"><h2>Parked by Type</h2><span class="card-sub">right now</span></div>
        <div class="card-body-x"><div class="chart-box"><canvas id="typeChart" aria-label="Vehicle type pie chart"></canvas></div></div>
    </div></div>
</div>

<div class="card-x">
    <div class="card-head"><h2>Recent Activity</h2><a class="small" href="${ctx}/records">All records <i class="bi bi-arrow-right"></i></a></div>
    <c:choose>
        <c:when test="${empty recent}">
            <div class="empty-state"><i class="bi bi-inbox"></i>No parking activity yet. Register the first vehicle from <a href="${ctx}/entry">Vehicle Entry</a>.</div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-x" id="recentTable">
                    <thead><tr><th>Ticket</th><th>Vehicle</th><th>Type</th><th>Slot</th><th>Entry</th><th>Exit</th><th>Status</th><th class="text-end">Amount</th></tr></thead>
                    <tbody>
                    <c:forEach var="r" items="${recent}">
                        <tr>
                            <td class="text-nowrap"><a class="mono" href="${ctx}/${r.active ? 'ticket' : 'receipt'}?id=${r.ticketId}"><c:out value="${r.ticketCode}" /></a></td>
                            <td><span class="reg-plate"><c:out value="${r.registrationNumber}" /></span></td>
                            <td><i class="bi ${r.vehicleType.icon} me-1"></i><c:out value="${r.vehicleType.label}" /></td>
                            <td><c:out value="${r.slotCode}" /></td>
                            <td class="text-nowrap"><c:out value="${r.entryTimeText}" /></td>
                            <td class="text-nowrap"><c:out value="${r.exitTimeText}" /></td>
                            <td><span class="badge-x badge-${fn:toLowerCase(r.status)}"><c:out value="${r.status.label}" /></span></td>
                            <td class="text-end"><c:out value="${r.totalAmountText}" /></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%-- Chart data: built by DashboardServlet with util.Json (strings are escaped for <script>). --%>
<script type="application/json" id="chart-data">${chartJson}</script>

<%@ include file="common/footer.jspf" %>
