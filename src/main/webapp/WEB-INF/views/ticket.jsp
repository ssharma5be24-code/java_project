<%@ include file="common/header.jspf" %>
<c:set var="t" value="${ticket}" />

<c:if test="${isNew}">
    <div class="allocation-banner" id="allocationBanner">
        <i class="bi bi-check-circle-fill"></i>
        <div>
            <div class="small text-uppercase fw-semibold">Slot allocated</div>
            <div class="big">Allocated <c:out value="${t.slot.slotCode}" /> &middot; <c:out value="${t.slot.floorName}" /> &middot; <c:out value="${fn:toUpperCase(t.slot.slotType)}" /></div>
            <div class="small">Best fit for a <c:out value="${fn:toLowerCase(t.vehicle.type.label)}" />: smallest compatible size, lowest floor, lowest slot number.</div>
        </div>
    </div>
</c:if>

<div class="ticket" id="ticketCard">
    <div class="ticket-head">
        <div class="brand"><i class="bi bi-p-square-fill"></i> ParkSmart &middot; Parking Ticket</div>
        <div class="ticket-code" id="ticketCode"><c:out value="${t.ticketCode}" /></div>
        <div class="d-flex justify-content-between align-items-end mt-2">
            <span class="reg-plate fs-6"><c:out value="${t.vehicle.registrationNumber}" /></span>
            <span class="badge-x ${t.active ? 'badge-active' : 'badge-completed'}"><c:out value="${t.status.label}" /></span>
        </div>
    </div>
    <div class="ticket-body">
        <div class="ticket-row"><span class="k">Slot</span><span class="v fs-5" id="ticketSlot"><c:out value="${t.slot.slotCode}" /></span></div>
        <div class="ticket-row"><span class="k">Floor</span><span class="v"><c:out value="${t.slot.floorName}" /></span></div>
        <div class="ticket-row"><span class="k">Slot size</span><span class="v"><c:out value="${t.slot.slotType.label}" /></span></div>
        <div class="ticket-row"><span class="k">Vehicle type</span><span class="v"><i class="bi ${t.vehicle.type.icon} me-1"></i><c:out value="${t.vehicle.type.label}" /></span></div>
        <c:if test="${not empty t.vehicle.customerName}">
            <div class="ticket-row"><span class="k">Customer</span><span class="v"><c:out value="${t.vehicle.customerName}" /></span></div>
        </c:if>
        <div class="ticket-row"><span class="k">Entry time</span><span class="v"><c:out value="${t.entryTimeText}" /></span></div>
        <c:choose>
            <c:when test="${t.active}">
                <div class="ticket-row"><span class="k">Tariff</span><span class="v">₹<fmt:formatNumber value="${rates[t.vehicle.type]}" minFractionDigits="2" /> per started hour (min. 1 hour)</span></div>
            </c:when>
            <c:otherwise>
                <div class="ticket-row"><span class="k">Exit time</span><span class="v"><c:out value="${t.exitTimeText}" /></span></div>
                <div class="ticket-row"><span class="k">Amount paid</span><span class="v"><c:out value="${t.totalAmountText}" /></span></div>
            </c:otherwise>
        </c:choose>
    </div>
    <div class="ticket-cut"></div>
    <div class="ticket-body text-center small text-secondary">
        Please keep this ticket. Present the ticket code <strong class="mono"><c:out value="${t.ticketCode}" /></strong> at the exit.
    </div>
</div>

<div class="d-flex flex-wrap gap-2 justify-content-center mt-4 no-print">
    <button type="button" class="btn btn-dark" data-print><i class="bi bi-printer me-1"></i>Print ticket</button>
    <a class="btn btn-primary" href="${ctx}/entry"><i class="bi bi-plus-lg me-1"></i>Next entry</a>
    <c:choose>
        <c:when test="${t.active}"><a class="btn btn-outline-danger" href="${ctx}/exit?q=${t.ticketCode}"><i class="bi bi-box-arrow-right me-1"></i>Check out</a></c:when>
        <c:otherwise><a class="btn btn-outline-success" href="${ctx}/receipt?id=${t.ticketId}"><i class="bi bi-receipt me-1"></i>View receipt</a></c:otherwise>
    </c:choose>
    <a class="btn btn-light" href="${ctx}/layout"><i class="bi bi-buildings me-1"></i>Layout</a>
</div>

<%@ include file="common/footer.jspf" %>
