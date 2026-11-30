<%@ include file="common/header.jspf" %>

<div class="row g-3">
    <div class="col-lg-7">
        <div class="card-x">
            <div class="card-head"><h2><i class="bi bi-box-arrow-in-right me-2 text-primary"></i>Register Vehicle Entry</h2>
                <span class="card-sub">best-fit slot is allocated automatically</span></div>
            <div class="card-body-x">
                <c:if test="${not empty error}">
                    <div class="alert alert-danger d-flex align-items-start gap-2" role="alert" id="entryError" data-error-type="${errorType}">
                        <i class="bi bi-exclamation-octagon-fill mt-1"></i>
                        <div><strong>Entry not registered.</strong> <c:out value="${error}" /></div>
                    </div>
                </c:if>
                <form method="post" action="${ctx}/entry" id="entryForm" novalidate>
                    <div class="mb-4">
                        <label class="form-label" for="registrationNumber">Registration number <span class="text-danger">*</span></label>
                        <input type="text" class="form-control form-control-lg reg-input ${not empty error && errorType == 'InvalidVehicleException' ? 'is-invalid' : ''}"
                               id="registrationNumber" name="registrationNumber" maxlength="20" autocomplete="off" autofocus required
                               placeholder="PB10AB1234" value="${fn:escapeXml(formRegistration)}"
                               pattern="[A-Za-z0-9 \-]{6,20}" aria-describedby="regHelp">
                        <div id="regHelp" class="form-text">Indian format, e.g. <span class="mono">PB10AB1234</span>, <span class="mono">DL3C1234</span> or Bharat series <span class="mono">22BH1234AA</span>. Spaces and hyphens are ignored.</div>
                    </div>

                    <div class="mb-4">
                        <span class="form-label d-block mb-2">Vehicle type <span class="text-danger">*</span></span>
                        <div class="choice-grid" role="radiogroup" aria-label="Vehicle type">
                            <c:forEach var="t" items="${vehicleTypes}" varStatus="st">
                                <div class="choice">
                                    <input type="radio" name="vehicleType" id="type-${t}" value="${t}"
                                        ${formVehicleType == t.name() || (empty formVehicleType && t == 'CAR') ? 'checked' : ''}>
                                    <label for="type-${t}">
                                        <i class="bi ${t.icon}"></i>
                                        <span class="choice-title"><c:out value="${t.label}" /></span>
                                        <span class="choice-sub">₹<fmt:formatNumber value="${rates[t]}" minFractionDigits="0" maxFractionDigits="2" /> / hour</span>
                                    </label>
                                </div>
                            </c:forEach>
                        </div>
                        <div class="form-text">Bike &rarr; Small (falls back to Medium, Large) &middot; Car &rarr; Medium (falls back to Large) &middot; Truck &rarr; Large only.</div>
                    </div>

                    <div class="mb-4">
                        <label class="form-label" for="customerName">Customer name <span class="text-secondary fw-normal">(optional)</span></label>
                        <input type="text" class="form-control" id="customerName" name="customerName" maxlength="100"
                               placeholder="e.g. Harpreet Singh" value="${fn:escapeXml(formCustomerName)}">
                    </div>

                    <div class="d-flex gap-2">
                        <button type="submit" class="btn btn-primary btn-lg px-4"><i class="bi bi-ticket-perforated me-2"></i>Allocate slot &amp; issue ticket</button>
                        <a href="${ctx}/entry" class="btn btn-light btn-lg">Clear</a>
                    </div>
                </form>
            </div>
        </div>
    </div>
    <div class="col-lg-5">
        <div class="card-x mb-3">
            <div class="card-head"><h2>Free capacity</h2><a class="small" href="${ctx}/layout">Layout <i class="bi bi-arrow-right"></i></a></div>
            <div class="card-body-x">
                <div class="row text-center g-2">
                    <c:forEach var="e" items="${freeBySize}">
                        <div class="col-4">
                            <div class="p-3 rounded-3 ${e.value > 0 ? 'tone-green' : 'tone-red'}">
                                <div class="fs-3 fw-bold" id="free-${e.key}"><c:out value="${e.value}" /></div>
                                <div class="small fw-semibold"><c:out value="${e.key.label}" /></div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </div>
        <div class="card-x">
            <div class="card-head"><h2>How allocation works</h2></div>
            <div class="card-body-x small text-secondary">
                <ol class="mb-0 ps-3">
                    <li class="mb-1">The registration number is validated and normalised.</li>
                    <li class="mb-1">A vehicle can hold only one active ticket at a time.</li>
                    <li class="mb-1">The <strong>smallest compatible</strong> free slot is chosen, then the <strong>lowest floor</strong>, then the <strong>lowest slot number</strong>.</li>
                    <li>The slot is claimed atomically, so two counters can never get the same slot.</li>
                </ol>
            </div>
        </div>
    </div>
</div>

<%@ include file="common/footer.jspf" %>
