<%@ include file="common/header.jspf" %>

<div class="card-x mb-3">
    <div class="card-body-x">
        <form method="get" action="${ctx}/exit" class="row g-2 align-items-end" role="search">
            <div class="col-md">
                <label class="form-label" for="q">Ticket code or registration number</label>
                <div class="input-group input-group-lg">
                    <span class="input-group-text bg-white"><i class="bi bi-search"></i></span>
                    <input type="text" class="form-control mono" id="q" name="q" value="${fn:escapeXml(q)}" autofocus
                           placeholder="PS-000042 or PB10AB1234" autocomplete="off" required>
                </div>
            </div>
            <div class="col-md-auto"><button class="btn btn-primary btn-lg px-4" type="submit">Find vehicle</button></div>
        </form>
    </div>
</div>

<c:if test="${not empty lookupError}">
    <div class="alert alert-warning d-flex gap-2 align-items-start" role="alert" id="lookupError">
        <i class="bi bi-exclamation-triangle-fill mt-1"></i>
        <div><c:out value="${lookupError}" />
            <c:if test="${not empty failedTicketId}"> <a href="${ctx}/receipt?id=${failedTicketId}">View receipt</a></c:if>
        </div>
    </div>
</c:if>

<c:choose>
<c:when test="${not empty preview}">
    <c:set var="t" value="${preview.ticket}" />
    <c:set var="b" value="${preview.quote}" />
    <div class="row g-3">
        <div class="col-lg-6">
            <div class="card-x h-100">
                <div class="card-head"><h2>Ticket <span class="mono"><c:out value="${t.ticketCode}" /></span></h2>
                    <span class="badge-x badge-active"><c:out value="${t.status.label}" /></span></div>
                <div class="card-body-x">
                    <div class="ticket-row"><span class="k">Vehicle</span><span class="v"><span class="reg-plate"><c:out value="${t.vehicle.registrationNumber}" /></span></span></div>
                    <div class="ticket-row"><span class="k">Type</span><span class="v"><i class="bi ${t.vehicle.type.icon} me-1"></i><c:out value="${t.vehicle.type.label}" /></span></div>
                    <c:if test="${not empty t.vehicle.customerName}"><div class="ticket-row"><span class="k">Customer</span><span class="v"><c:out value="${t.vehicle.customerName}" /></span></div></c:if>
                    <div class="ticket-row"><span class="k">Slot</span><span class="v"><c:out value="${t.slot.slotCode}" /> &middot; <c:out value="${t.slot.floorName}" /></span></div>
                    <h3 class="h6 mt-4 mb-2 text-uppercase text-secondary small fw-bold">Billing breakdown</h3>
                    <table class="table bill-table mb-0" id="billTable">
                        <tbody>
                        <tr><td class="text-secondary">Entry time</td><td class="text-end fw-semibold"><c:out value="${b.entryTimeText}" /></td></tr>
                        <tr><td class="text-secondary">Exit time (now)</td><td class="text-end fw-semibold"><c:out value="${b.exitTimeText}" /></td></tr>
                        <tr><td class="text-secondary">Duration</td><td class="text-end fw-semibold" id="billDuration"><c:out value="${b.durationText}" /></td></tr>
                        <tr><td class="text-secondary">Billed hours <span class="small">(every started hour, min. 1)</span></td><td class="text-end fw-semibold" id="billHours"><c:out value="${b.billedHours}" /></td></tr>
                        <tr><td class="text-secondary">Hourly rate</td><td class="text-end fw-semibold"><c:out value="${b.hourlyRateText}" /></td></tr>
                        <tr class="bill-total"><td>Total due</td><td class="text-end" id="billTotal"><c:out value="${b.amountText}" /></td></tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
        <div class="col-lg-6">
            <div class="card-x h-100">
                <div class="card-head"><h2>Payment</h2><span class="card-sub">simulated &mdash; no real money is charged</span></div>
                <div class="card-body-x">
                    <c:if test="${not empty paymentError}">
                        <div class="alert alert-danger py-2" role="alert" id="paymentError"><i class="bi bi-x-octagon-fill me-1"></i><c:out value="${paymentError}" /></div>
                    </c:if>
                    <form method="post" action="${ctx}/checkout" id="checkoutForm" novalidate>
                        <input type="hidden" name="ticketId" value="${t.ticketId}">
                        <c:set var="chosen" value="${empty formMethod ? 'CASH' : formMethod}" />
                        <div class="choice-grid cols-3 mb-3" role="radiogroup" aria-label="Payment method">
                            <c:forEach var="m" items="${paymentMethods}">
                                <div class="choice">
                                    <input type="radio" name="paymentMethod" id="pm-${m}" value="${m}" ${chosen == m.name() ? 'checked' : ''}>
                                    <label for="pm-${m}"><i class="bi ${m.icon}"></i><span class="choice-title"><c:out value="${m.label}" /></span></label>
                                </div>
                            </c:forEach>
                        </div>
                        <div data-method="CASH" class="mb-3">
                            <label class="form-label" for="amountTendered">Cash received (₹)</label>
                            <input type="text" inputmode="decimal" class="form-control form-control-lg" id="amountTendered" name="amountTendered"
                                   placeholder="${b.amount}" value="${fn:escapeXml(formTendered)}">
                            <div class="form-text">Must be at least <c:out value="${b.amountText}" />. Change is calculated automatically.</div>
                        </div>
                        <div data-method="UPI" class="mb-3 d-none">
                            <label class="form-label" for="upiRef">UPI transaction reference</label>
                            <input type="text" class="form-control form-control-lg mono" id="upiRef" name="paymentReference" maxlength="35"
                                   placeholder="e.g. 412345678901" value="${chosen == 'UPI' ? fn:escapeXml(formReference) : ''}">
                            <div class="form-text">8&ndash;35 letters or digits, as shown in the customer's UPI app.</div>
                        </div>
                        <div data-method="CARD" class="mb-3 d-none">
                            <label class="form-label" for="cardLast4">Card &mdash; last 4 digits only</label>
                            <input type="text" inputmode="numeric" class="form-control form-control-lg mono" id="cardLast4" name="paymentReference" maxlength="4"
                                   placeholder="1234" value="${chosen == 'CARD' ? fn:escapeXml(formReference) : ''}">
                            <div class="form-text">For security, never enter or store the full card number.</div>
                        </div>
                        <button type="submit" class="btn btn-success btn-lg w-100"><i class="bi bi-check2-circle me-2"></i>Confirm payment of <c:out value="${b.amountText}" /></button>
                        <p class="small text-secondary mt-2 mb-0">The final amount is recalculated on the server at the moment of payment.</p>
                    </form>
                </div>
            </div>
        </div>
    </div>
</c:when>
<c:when test="${empty q}">
    <div class="card-x"><div class="empty-state"><i class="bi bi-upc-scan"></i>
        Enter the ticket code printed on the customer's ticket, or the vehicle's registration number.<br>
        <a href="${ctx}/records?status=ACTIVE">See all parked vehicles</a></div></div>
</c:when>
</c:choose>

<%@ include file="common/footer.jspf" %>
