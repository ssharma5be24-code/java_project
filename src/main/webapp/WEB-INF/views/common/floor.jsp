<%-- One floor: header with summary bar + grid of slot tiles. Expects request attribute "floor". --%>
<c:set var="f" value="${requestScope.floor}" />
<section class="card-x mb-3">
    <div class="card-head flex-wrap">
        <div>
            <h2><i class="bi bi-layers me-2 text-primary"></i><c:out value="${f.floorName}" /> <span class="text-secondary fw-normal">&middot; Level <c:out value="${f.floorNumber}" /></span></h2>
        </div>
        <div class="d-flex align-items-center gap-3 small" style="min-width:260px">
            <div class="floor-bar flex-grow-1" title="${f.occupiedCount} occupied, ${f.availableCount} available, ${f.maintenanceCount} maintenance">
                <span class="occ" style="width:${f.occupiedCount * 100 / f.totalCount}%"></span>
                <span class="mnt" style="width:${f.maintenanceCount * 100 / f.totalCount}%"></span>
                <span class="avl" style="width:${f.availableCount * 100 / f.totalCount}%"></span>
            </div>
            <span class="text-nowrap"><strong><c:out value="${f.availableCount}" /></strong>/<c:out value="${f.totalCount}" /> free</span>
            <span class="text-nowrap text-secondary"><fmt:formatNumber value="${f.occupancyPercent}" maxFractionDigits="1" />% full</span>
        </div>
    </div>
    <div class="card-body-x">
        <div class="slot-grid">
            <c:forEach var="s" items="${f.slots}">
                <c:set var="st" value="${fn:toLowerCase(s.status)}" />
                <button type="button" class="slot ${st}" data-bs-toggle="modal" data-bs-target="#slotModal"
                        data-id="${s.slotId}" data-code="${fn:escapeXml(s.slotCode)}" data-floor="${fn:escapeXml(s.floorName)}"
                        data-type="${s.slotType.label}" data-status="${s.status}" data-status-label="${s.status.label}"
                        data-reg="${fn:escapeXml(s.currentRegistration)}" data-ticket="${s.currentTicketCode}"
                        data-exit-url="${ctx}/exit?q=${s.currentTicketCode}"
                        aria-label="Slot ${fn:escapeXml(s.slotCode)}, ${s.slotType.label}, ${s.status.label}">
                    <span class="slot-type"><c:out value="${s.slotType.shortCode}" /></span>
                    <div class="slot-code"><c:out value="${s.slotCode}" /></div>
                    <div class="slot-state"><c:out value="${s.status.label}" /></div>
                    <c:if test="${s.occupied}"><div class="slot-reg"><c:out value="${s.currentRegistration}" /></div></c:if>
                    <c:if test="${s.maintenance}"><div class="slot-reg"><i class="bi bi-cone-striped"></i></div></c:if>
                </button>
            </c:forEach>
        </div>
    </div>
</section>
