<%@ include file="common/header.jspf" %>
<c:set var="qs" value="${filter.toQueryStringWithoutStatus()}" />

<div class="card-x mb-3">
    <div class="card-body-x">
        <form method="get" action="${ctx}/records" class="row g-2 align-items-end" id="filterForm">
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label" for="f-reg">Registration</label>
                <input type="text" class="form-control mono" id="f-reg" name="reg" value="${fn:escapeXml(filter.registration)}" placeholder="PB10">
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label" for="f-ticket">Ticket</label>
                <input type="text" class="form-control mono" id="f-ticket" name="ticket" value="${empty filter.ticketId ? '' : filter.ticketId}" placeholder="PS-000042">
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label" for="f-type">Vehicle type</label>
                <select class="form-select" id="f-type" name="type">
                    <option value="">All types</option>
                    <c:forEach var="t" items="${vehicleTypes}">
                        <option value="${t}" ${filter.vehicleType == t ? 'selected' : ''}><c:out value="${t.label}" /></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label" for="f-status">Status</label>
                <select class="form-select" id="f-status" name="status">
                    <option value="">All</option>
                    <c:forEach var="s" items="${statuses}">
                        <option value="${s}" ${filter.status == s ? 'selected' : ''}><c:out value="${s.label}" /></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label" for="f-from">From</label>
                <input type="date" class="form-control" id="f-from" name="from" value="${filter.fromDate}">
            </div>
            <div class="col-6 col-md-3 col-xl-2">
                <label class="form-label" for="f-to">To</label>
                <input type="date" class="form-control" id="f-to" name="to" value="${filter.toDate}">
            </div>
            <div class="col-12 d-flex gap-2 justify-content-end">
                <button type="submit" class="btn btn-primary px-4"><i class="bi bi-funnel me-1"></i>Apply</button>
                <a class="btn btn-light px-4" href="${ctx}/records">Reset</a>
            </div>
        </form>
    </div>
</div>

<c:forEach var="w" items="${warnings}">
    <div class="alert alert-warning py-2"><i class="bi bi-info-circle me-1"></i><c:out value="${w}" /></div>
</c:forEach>

<div class="card-x">
    <div class="card-head flex-wrap">
        <ul class="nav nav-pills nav-pills-x">
            <li class="nav-item"><a class="nav-link ${empty filter.status ? 'active' : ''}" href="${ctx}/records${empty qs ? '' : '?'}${qs}">All</a></li>
            <li class="nav-item"><a class="nav-link ${filter.status == 'ACTIVE' ? 'active' : ''}" href="${ctx}/records?status=ACTIVE${empty qs ? '' : '&amp;'}${qs}">Active</a></li>
            <li class="nav-item"><a class="nav-link ${filter.status == 'COMPLETED' ? 'active' : ''}" href="${ctx}/records?status=COMPLETED${empty qs ? '' : '&amp;'}${qs}">Completed</a></li>
        </ul>
        <span class="card-sub" id="recordCount">
            <c:choose>
                <c:when test="${result.totalCount == 0}">No records</c:when>
                <c:otherwise>Showing <c:out value="${result.firstItemNumber}" />&ndash;<c:out value="${result.lastItemNumber}" /> of <c:out value="${result.totalCount}" /></c:otherwise>
            </c:choose>
        </span>
    </div>
    <c:choose>
        <c:when test="${empty result.items}">
            <div class="empty-state"><i class="bi bi-search"></i>
                <c:choose>
                    <c:when test="${filter.unfiltered}">No parking records yet. Vehicles you register will appear here.</c:when>
                    <c:otherwise>No records match these filters. <a href="${ctx}/records">Clear all filters</a></c:otherwise>
                </c:choose>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-x" id="recordsTable">
                    <thead><tr><th>Ticket</th><th>Vehicle</th><th>Type</th><th>Customer</th><th>Slot</th><th>Entry</th><th>Exit</th><th>Duration</th><th>Status</th><th>Paid via</th><th class="text-end">Amount</th></tr></thead>
                    <tbody>
                    <c:forEach var="r" items="${result.items}">
                        <tr>
                            <td class="text-nowrap"><a class="mono" href="${ctx}/${r.active ? 'ticket' : 'receipt'}?id=${r.ticketId}"><c:out value="${r.ticketCode}" /></a></td>
                            <td><span class="reg-plate"><c:out value="${r.registrationNumber}" /></span></td>
                            <td class="text-nowrap"><i class="bi ${r.vehicleType.icon} me-1"></i><c:out value="${r.vehicleType.label}" /></td>
                            <td class="text-nowrap"><c:out value="${empty r.customerName ? '—' : r.customerName}" /></td>
                            <td class="text-nowrap"><c:out value="${r.slotCode}" /> <span class="text-secondary small"><c:out value="${r.floorName}" /></span></td>
                            <td class="text-nowrap"><c:out value="${r.entryTimeText}" /></td>
                            <td class="text-nowrap"><c:out value="${r.exitTimeText}" /></td>
                            <td class="text-nowrap">
                                <c:choose>
                                    <c:when test="${r.active}"><span data-elapsed="${r.elapsedSeconds}"><c:out value="${r.durationText}" /></span> <span class="text-warning small">&#9679; live</span></c:when>
                                    <c:otherwise><c:out value="${r.durationText}" /></c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="badge-x badge-${fn:toLowerCase(r.status)}"><c:out value="${r.status.label}" /></span></td>
                            <td><c:out value="${empty r.paymentMethod ? '—' : r.paymentMethod.label}" /></td>
                            <td class="text-end fw-semibold text-nowrap">
                                <c:choose>
                                    <c:when test="${r.active}"><a class="btn btn-sm btn-outline-danger" href="${ctx}/exit?q=${r.ticketCode}">Check out</a></c:when>
                                    <c:otherwise><c:out value="${r.totalAmountText}" /></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
            <c:if test="${result.totalPages > 1}">
                <c:set var="fqs" value="${filter.toQueryString()}" />
                <c:set var="base" value="${ctx}/records?${empty fqs ? '' : fqs}${empty fqs ? '' : '&amp;'}page=" />
                <nav class="d-flex justify-content-between align-items-center p-3 border-top" aria-label="Pagination">
                    <span class="small text-secondary">Page <c:out value="${result.page}" /> of <c:out value="${result.totalPages}" /></span>
                    <ul class="pagination pagination-sm mb-0">
                        <li class="page-item ${result.hasPrevious ? '' : 'disabled'}"><a class="page-link" href="${base}${result.page - 1}">&laquo; Prev</a></li>
                        <c:forEach var="i" begin="${result.page - 2 < 1 ? 1 : result.page - 2}" end="${result.page + 2 > result.totalPages ? result.totalPages : result.page + 2}">
                            <li class="page-item ${i == result.page ? 'active' : ''}"><a class="page-link" href="${base}${i}">${i}</a></li>
                        </c:forEach>
                        <li class="page-item ${result.hasNext ? '' : 'disabled'}"><a class="page-link" href="${base}${result.page + 1}">Next &raquo;</a></li>
                    </ul>
                </nav>
            </c:if>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="common/footer.jspf" %>
