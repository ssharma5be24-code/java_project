<%@ include file="common/header.jspf" %>

<div class="card-x mb-3">
    <div class="card-body-x d-flex flex-wrap gap-3 justify-content-between align-items-center py-3">
        <div class="legend">
            <span><span class="dot dot-available"></span>Available</span>
            <span><span class="dot dot-occupied"></span>Occupied</span>
            <span><span class="dot dot-maintenance"></span>Maintenance</span>
            <span class="ms-md-2"><strong>S</strong> Small &middot; <strong>M</strong> Medium &middot; <strong>L</strong> Large</span>
        </div>
        <div class="d-flex gap-3 small">
            <span><strong class="text-success"><c:out value="${stats.availableSlots}" /></strong> available</span>
            <span><strong class="text-danger"><c:out value="${stats.occupiedSlots}" /></strong> occupied</span>
            <span><strong class="text-secondary"><c:out value="${stats.maintenanceSlots}" /></strong> maintenance</span>
        </div>
    </div>
</div>

<ul class="nav nav-pills nav-pills-x mb-3" role="tablist">
    <li class="nav-item" role="presentation">
        <button class="nav-link active" data-bs-toggle="pill" data-bs-target="#floor-all" type="button" role="tab">All floors</button>
    </li>
    <c:forEach var="f" items="${floors}">
        <li class="nav-item" role="presentation">
            <button class="nav-link" data-bs-toggle="pill" data-bs-target="#floor-${f.floorNumber}" type="button" role="tab"><c:out value="${f.floorName}" /></button>
        </li>
    </c:forEach>
</ul>

<%-- The floor markup is generated once per tab: "All floors" shows every floor, each single tab one floor. --%>
<div class="tab-content">
    <div class="tab-pane fade show active" id="floor-all" role="tabpanel">
        <c:forEach var="f" items="${floors}">
            <c:set var="floor" value="${f}" scope="request" />
            <jsp:include page="common/floor.jsp" />
        </c:forEach>
    </div>
    <c:forEach var="f" items="${floors}">
        <div class="tab-pane fade" id="floor-${f.floorNumber}" role="tabpanel">
            <c:set var="floor" value="${f}" scope="request" />
            <jsp:include page="common/floor.jsp" />
        </div>
    </c:forEach>
</div>

<%-- One shared modal, filled from the clicked tile's data-* attributes by app.js --%>
<div class="modal fade" id="slotModal" tabindex="-1" aria-labelledby="slotModalTitle" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="slotModalTitle"><i class="bi bi-p-square me-2"></i>Slot <span data-f="code"></span></h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
            </div>
            <div class="modal-body">
                <div class="ticket-row"><span class="k">Floor</span><span class="v" data-f="floor"></span></div>
                <div class="ticket-row"><span class="k">Slot size</span><span class="v" data-f="type"></span></div>
                <div class="ticket-row"><span class="k">Status</span><span class="v"><span data-f="status"></span></span></div>
                <div data-f="occupied" class="d-none">
                    <div class="ticket-row"><span class="k">Vehicle</span><span class="v"><span class="reg-plate" data-f="reg"></span></span></div>
                    <div class="ticket-row"><span class="k">Ticket</span><span class="v mono" data-f="ticket"></span></div>
                    <a class="btn btn-danger w-100 mt-3" data-f="exitLink" href="#"><i class="bi bi-box-arrow-right me-1"></i>Go to exit &amp; billing</a>
                </div>
                <form data-f="maintForm" method="post" action="${ctx}/slots/maintenance" class="mt-3">
                    <input type="hidden" name="slotId" value="">
                    <input type="hidden" name="action" value="">
                    <button type="submit" class="btn btn-outline-secondary w-100">Toggle maintenance</button>
                    <div class="form-text">Maintenance slots are never allocated. Occupied slots cannot be changed.</div>
                </form>
            </div>
        </div>
    </div>
</div>

<%@ include file="common/footer.jspf" %>
