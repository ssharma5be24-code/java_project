<%@ include file="common/header.jspf" %>
<c:set var="t" value="${receipt.ticket}" />
<c:set var="p" value="${receipt.payment}" />

<div class="ticket" id="receiptCard">
    <div class="ticket-head">
        <div class="brand"><i class="bi bi-p-square-fill"></i> ParkSmart &middot; Payment Receipt</div>
        <div class="ticket-code" id="receiptNumber"><c:out value="${p.receiptNumber}" /></div>
        <div class="d-flex justify-content-between align-items-end mt-2">
            <span class="reg-plate fs-6"><c:out value="${t.vehicle.registrationNumber}" /></span>
            <span class="badge-x badge-completed">Paid</span>
        </div>
    </div>
    <div class="ticket-body">
        <div class="ticket-row"><span class="k">Ticket</span><span class="v mono"><c:out value="${t.ticketCode}" /></span></div>
        <div class="ticket-row"><span class="k">Vehicle type</span><span class="v"><c:out value="${t.vehicle.type.label}" /></span></div>
        <div class="ticket-row"><span class="k">Slot</span><span class="v"><c:out value="${t.slot.slotCode}" /> &middot; <c:out value="${t.slot.floorName}" /></span></div>
        <div class="ticket-row"><span class="k">Entry</span><span class="v"><c:out value="${t.entryTimeText}" /></span></div>
        <div class="ticket-row"><span class="k">Exit</span><span class="v"><c:out value="${t.exitTimeText}" /></span></div>
        <div class="ticket-row"><span class="k">Duration</span><span class="v"><c:out value="${t.durationText}" /></span></div>
        <div class="ticket-row"><span class="k">Billed</span><span class="v"><c:out value="${t.billedHours}" /> h &times; <c:out value="${t.hourlyRateText}" /></span></div>
        <div class="ticket-row"><span class="k">Payment method</span><span class="v"><i class="bi ${p.method.icon} me-1"></i><c:out value="${p.method.label}" /></span></div>
        <c:if test="${not empty p.reference}">
            <div class="ticket-row"><span class="k">Reference</span><span class="v mono" id="paymentReference"><c:out value="${p.reference}" /></span></div>
        </c:if>
        <div class="ticket-row"><span class="k">Paid at</span><span class="v"><c:out value="${p.paymentTimeText}" /></span></div>
    </div>
    <div class="ticket-cut"></div>
    <div class="ticket-body d-flex justify-content-between align-items-center">
        <span class="text-secondary">Total paid</span>
        <span class="ticket-total" id="receiptTotal"><c:out value="${p.amountText}" /></span>
    </div>
</div>

<div class="d-flex flex-wrap gap-2 justify-content-center mt-4 no-print">
    <button type="button" class="btn btn-dark" data-print><i class="bi bi-printer me-1"></i>Print receipt</button>
    <a class="btn btn-primary" href="${ctx}/exit"><i class="bi bi-box-arrow-right me-1"></i>Next exit</a>
    <a class="btn btn-light" href="${ctx}/layout"><i class="bi bi-buildings me-1"></i>Layout</a>
    <a class="btn btn-light" href="${ctx}/dashboard"><i class="bi bi-grid-1x2 me-1"></i>Dashboard</a>
</div>

<%@ include file="common/footer.jspf" %>
