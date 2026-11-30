/*
 * ParkSmart front-end behaviour (progressive enhancement only: every page works
 * without JavaScript except the charts and the live clock).
 */
(function () {
    'use strict';

    var COLORS = {
        green: '#16a34a', red: '#dc2626', amber: '#d97706', grey: '#9ca3af',
        navy: '#0f1e3d', blue: '#2563eb', sky: '#38bdf8', violet: '#7c3aed'
    };

    /* ------------------------------------------------------------ live clock (IST) */
    function startClock() {
        var el = document.getElementById('liveClock');
        if (!el) { return; }
        var fmt;
        try {
            fmt = new Intl.DateTimeFormat('en-IN', {
                timeZone: 'Asia/Kolkata', weekday: 'short', day: '2-digit', month: 'short',
                year: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: true
            });
        } catch (e) {
            fmt = null;
        }
        function tick() {
            el.textContent = fmt ? fmt.format(new Date()) + ' IST' : new Date().toLocaleString();
        }
        tick();
        setInterval(tick, 1000);
    }

    /* ------------------------------------------------------------ live durations */
    // Elements with data-elapsed="<seconds at page load>" keep counting up.
    function startDurations() {
        var els = document.querySelectorAll('[data-elapsed]');
        if (!els.length) { return; }
        var loaded = Date.now();
        function text(sec) {
            var m = Math.floor(sec / 60), d = Math.floor(m / 1440), h = Math.floor(m / 60) % 24, mm = m % 60;
            return (d > 0 ? d + ' d ' : '') + (d > 0 || h > 0 ? h + ' h ' : '') + mm + ' min';
        }
        function tick() {
            var add = Math.floor((Date.now() - loaded) / 1000);
            els.forEach(function (el) {
                el.textContent = text(parseInt(el.getAttribute('data-elapsed'), 10) + add);
            });
        }
        setInterval(tick, 30000);
    }

    /* ------------------------------------------------------------ charts */
    function chartData() {
        var node = document.getElementById('chart-data');
        if (!node) { return null; }
        try { return JSON.parse(node.textContent); } catch (e) { return null; }
    }

    function inr(v) {
        return '₹' + Number(v).toLocaleString('en-IN', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
    }

    function baseOptions(extra) {
        var o = {
            responsive: true, maintainAspectRatio: false,
            plugins: { legend: { position: 'bottom', labels: { usePointStyle: true, boxWidth: 8, padding: 16 } } }
        };
        return Object.assign(o, extra || {});
    }

    function makeChart(id, config) {
        var el = document.getElementById(id);
        if (!el || typeof Chart === 'undefined') { return; }
        new Chart(el, config);
    }

    function dashboardCharts(d) {
        makeChart('occupancyChart', {
            type: 'doughnut',
            data: {
                labels: ['Occupied', 'Available', 'Maintenance'],
                datasets: [{ data: d.occupancy, backgroundColor: [COLORS.red, COLORS.green, COLORS.grey], borderWidth: 0 }]
            },
            options: baseOptions({ cutout: '68%' })
        });
        makeChart('floorChart', {
            type: 'bar',
            data: {
                labels: d.floors.labels,
                datasets: [
                    { label: 'Occupied', data: d.floors.occupied, backgroundColor: COLORS.red, borderRadius: 4 },
                    { label: 'Available', data: d.floors.available, backgroundColor: COLORS.green, borderRadius: 4 },
                    { label: 'Maintenance', data: d.floors.maintenance, backgroundColor: COLORS.grey, borderRadius: 4 }
                ]
            },
            options: baseOptions({
                scales: {
                    x: { stacked: true, grid: { display: false } },
                    y: { stacked: true, beginAtZero: true, ticks: { precision: 0 } }
                }
            })
        });
        makeChart('typeChart', {
            type: 'pie',
            data: {
                labels: d.types.labels,
                datasets: [{ data: d.types.counts, backgroundColor: [COLORS.sky, COLORS.blue, COLORS.navy], borderWidth: 0 }]
            },
            options: baseOptions()
        });
    }

    function reportCharts(d) {
        makeChart('revenueChart', {
            type: 'line',
            data: {
                labels: d.revenue.labels,
                datasets: [{
                    label: 'Revenue', data: d.revenue.amounts, borderColor: COLORS.blue,
                    backgroundColor: 'rgba(37,99,235,.12)', fill: true, tension: .35, pointRadius: 4
                }]
            },
            options: baseOptions({
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        callbacks: {
                            label: function (c) { return inr(c.parsed.y) + '  (' + d.revenue.visits[c.dataIndex] + ' visits)'; }
                        }
                    }
                },
                scales: { y: { beginAtZero: true, ticks: { callback: function (v) { return inr(v); } } }, x: { grid: { display: false } } }
            })
        });
        makeChart('servedTypeChart', {
            type: 'pie',
            data: {
                labels: d.types.labels,
                datasets: [{ data: d.types.counts, backgroundColor: [COLORS.sky, COLORS.blue, COLORS.navy], borderWidth: 0 }]
            },
            options: baseOptions()
        });
        makeChart('floorOccChart', {
            type: 'bar',
            data: {
                labels: d.floors.labels,
                datasets: [{ label: 'Occupancy %', data: d.floors.percent, backgroundColor: [COLORS.blue, COLORS.violet, COLORS.sky], borderRadius: 6 }]
            },
            options: baseOptions({
                indexAxis: 'y',
                plugins: { legend: { display: false } },
                scales: { x: { beginAtZero: true, max: 100, ticks: { callback: function (v) { return v + '%'; } } }, y: { grid: { display: false } } }
            })
        });
    }

    function startCharts() {
        var d = chartData();
        if (!d) { return; }
        if (d.occupancy) { dashboardCharts(d); }
        if (d.revenue) { reportCharts(d); }
    }

    /* ------------------------------------------------------------ layout: slot modal */
    function startSlotModal() {
        var modalEl = document.getElementById('slotModal');
        if (!modalEl) { return; }
        modalEl.addEventListener('show.bs.modal', function (ev) {
            var b = ev.relatedTarget;
            if (!b) { return; }
            var ds = b.dataset;
            modalEl.querySelector('[data-f=code]').textContent = ds.code;
            modalEl.querySelector('[data-f=floor]').textContent = ds.floor;
            modalEl.querySelector('[data-f=type]').textContent = ds.type;
            var st = modalEl.querySelector('[data-f=status]');
            st.textContent = ds.statusLabel;
            st.className = 'badge-x badge-' + ds.status.toLowerCase();
            var occ = modalEl.querySelector('[data-f=occupied]');
            var maint = modalEl.querySelector('[data-f=maintForm]');
            occ.classList.toggle('d-none', ds.status !== 'OCCUPIED');
            maint.classList.toggle('d-none', ds.status === 'OCCUPIED');
            if (ds.status === 'OCCUPIED') {
                modalEl.querySelector('[data-f=reg]').textContent = ds.reg || '';
                modalEl.querySelector('[data-f=ticket]').textContent = ds.ticket || '';
                modalEl.querySelector('[data-f=exitLink]').href = ds.exitUrl;
            } else {
                maint.querySelector('input[name=slotId]').value = ds.id;
                var enable = ds.status === 'AVAILABLE';
                maint.querySelector('input[name=action]').value = enable ? 'enable' : 'disable';
                var btn = maint.querySelector('button');
                btn.className = 'btn ' + (enable ? 'btn-outline-secondary' : 'btn-success');
                btn.innerHTML = enable
                    ? '<i class="bi bi-cone-striped me-1"></i>Mark under maintenance'
                    : '<i class="bi bi-check2-circle me-1"></i>Return to service';
            }
        });
    }

    /* ------------------------------------------------------------ exit: payment method */
    function startPaymentForm() {
        var form = document.getElementById('checkoutForm');
        if (!form) { return; }
        var radios = form.querySelectorAll('input[name=paymentMethod]');
        function sync() {
            var chosen = form.querySelector('input[name=paymentMethod]:checked');
            form.querySelectorAll('[data-method]').forEach(function (p) {
                var on = chosen && p.getAttribute('data-method') === chosen.value;
                p.classList.toggle('d-none', !on);
                p.querySelectorAll('input').forEach(function (i) { i.disabled = !on; });
            });
        }
        radios.forEach(function (r) { r.addEventListener('change', sync); });
        sync();
        form.addEventListener('submit', function () {
            var btn = form.querySelector('button[type=submit]');
            if (btn) { btn.disabled = true; btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Processing…'; }
        });
    }

    /* ------------------------------------------------------------ entry form */
    function startEntryForm() {
        var reg = document.getElementById('registrationNumber');
        if (reg) {
            reg.addEventListener('input', function () {
                var pos = reg.selectionStart;
                reg.value = reg.value.toUpperCase();
                reg.setSelectionRange(pos, pos);
            });
        }
        var form = document.getElementById('entryForm');
        if (form) {
            form.addEventListener('submit', function () {
                var btn = form.querySelector('button[type=submit]');
                if (btn) { btn.disabled = true; btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Allocating…'; }
            });
        }
    }

    /* ------------------------------------------------------------ print buttons */
    function startPrint() {
        document.querySelectorAll('[data-print]').forEach(function (b) {
            b.addEventListener('click', function () { window.print(); });
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        startClock();
        startDurations();
        startCharts();
        startSlotModal();
        startPaymentForm();
        startEntryForm();
        startPrint();
    });
})();
