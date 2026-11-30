package com.parksmart.service;

import com.parksmart.config.TransactionManager;
import com.parksmart.enums.PaymentMethodType;
import com.parksmart.enums.SlotStatus;
import com.parksmart.enums.TicketStatus;
import com.parksmart.enums.VehicleType;
import com.parksmart.exception.DuplicateVehicleException;
import com.parksmart.exception.InvalidTicketException;
import com.parksmart.exception.InvalidVehicleException;
import com.parksmart.exception.NoCompatibleSlotException;
import com.parksmart.exception.ParkingException;
import com.parksmart.exception.ParkingFullException;
import com.parksmart.exception.SlotUnavailableException;
import com.parksmart.model.BillQuote;
import com.parksmart.model.ExitPreview;
import com.parksmart.model.Page;
import com.parksmart.model.ParkingFloor;
import com.parksmart.model.ParkingSlot;
import com.parksmart.model.ParkingTicket;
import com.parksmart.model.Payment;
import com.parksmart.model.Receipt;
import com.parksmart.model.RecordFilter;
import com.parksmart.model.TicketRecord;
import com.parksmart.model.Vehicle;
import com.parksmart.model.VehicleFactory;
import com.parksmart.repository.ParkingRateRepository;
import com.parksmart.repository.ParkingSlotRepository;
import com.parksmart.repository.ParkingTicketRepository;
import com.parksmart.repository.PaymentRepository;
import com.parksmart.repository.VehicleRepository;
import com.parksmart.service.payment.PaymentDetails;
import com.parksmart.service.payment.PaymentMethodFactory;
import com.parksmart.util.RegistrationValidator;
import com.parksmart.util.TicketCodes;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Business workflows of the parking facility: vehicle entry (allocation), exit
 * (billing + payment), maintenance, and history lookups.
 * <p>
 * Each workflow that changes data runs in ONE database transaction via
 * {@link TransactionManager}, so a failure at any step leaves the database unchanged.
 * The current time comes from an injected {@link Clock} (system clock in production,
 * fixed clock in tests).
 */
public class ParkingService {

    /** How many times to retry when another request claims the chosen slot first. */
    static final int MAX_CLAIM_ATTEMPTS = 3;
    static final int MAX_NAME_LENGTH = 100;

    private final TransactionManager tx;
    private final VehicleRepository vehicles;
    private final ParkingSlotRepository slots;
    private final ParkingTicketRepository tickets;
    private final PaymentRepository payments;
    private final ParkingRateRepository rates;
    private final ParkingAllocationService allocation;
    private final BillingService billing;
    private final Clock clock;

    public ParkingService(TransactionManager tx, VehicleRepository vehicles, ParkingSlotRepository slots,
                          ParkingTicketRepository tickets, PaymentRepository payments, ParkingRateRepository rates,
                          ParkingAllocationService allocation, BillingService billing, Clock clock) {
        this.tx = tx;
        this.vehicles = vehicles;
        this.slots = slots;
        this.tickets = tickets;
        this.payments = payments;
        this.rates = rates;
        this.allocation = allocation;
        this.billing = billing;
        this.clock = clock;
    }

    /** Current time, truncated to whole seconds (DATETIME has no fractions). */
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    // ================================================================== ENTRY

    /**
     * Registers a vehicle entry: validates input, finds the best free slot, claims it
     * atomically and issues an ACTIVE ticket - all in one transaction.
     *
     * @throws InvalidVehicleException    bad registration / type, or registration known with another type
     * @throws DuplicateVehicleException  the vehicle is already parked
     * @throws ParkingFullException       no free slot at all
     * @throws NoCompatibleSlotException  free slots exist but none fits this vehicle
     * @throws SlotUnavailableException   lost the race for the last suitable slots
     */
    public ParkingTicket parkVehicle(String rawRegistration, String rawType, String rawCustomerName)
            throws ParkingException {
        // 1. validate input before touching the database
        String registration = RegistrationValidator.validate(rawRegistration);
        VehicleType type = VehicleType.fromString(rawType);
        String customerName = cleanName(rawCustomerName);

        return tx.inTransaction(conn -> {
            LocalDateTime entryTime = now();

            // 2. find (and lock) or create the vehicle
            Vehicle vehicle = findOrCreateVehicle(conn, registration, type, customerName, entryTime);

            // 3. one active ticket per vehicle
            Optional<ParkingTicket> active = tickets.findActiveByVehicleId(conn, vehicle.getId());
            if (active.isPresent()) {
                ParkingTicket t = active.get();
                throw new DuplicateVehicleException("Vehicle " + registration + " is already parked at "
                        + t.getSlot().getSlotCode() + " (ticket " + t.getTicketCode() + ", since "
                        + t.getEntryTimeText() + ").");
            }

            // 4-5. choose the best slot and claim it; retry if a concurrent request wins it
            Set<Integer> lostSlots = new HashSet<>();
            for (int attempt = 1; attempt <= MAX_CLAIM_ATTEMPTS; attempt++) {
                List<ParkingSlot> candidates =
                        new ArrayList<>(slots.findAvailableByTypes(conn, vehicle.getCompatibleSlotTypes()));
                candidates.removeIf(s -> lostSlots.contains(s.getSlotId()));
                if (candidates.isEmpty()) {
                    if (slots.countAvailable(conn) == 0) {
                        throw new ParkingFullException("Parking is full. No slots are available right now.");
                    }
                    throw new NoCompatibleSlotException("No " + compatibleText(vehicle) + " slot is free for a "
                            + type.getLabel().toLowerCase() + " right now. Other slot sizes are still available.");
                }
                Optional<ParkingSlot> best = allocation.selectBestSlot(vehicle, candidates);
                if (best.isEmpty()) {
                    throw new NoCompatibleSlotException("No suitable slot found for this "
                            + type.getLabel().toLowerCase() + ".");
                }
                ParkingSlot slot = best.get();
                if (!slots.claimSlot(conn, slot.getSlotId())) {
                    lostSlots.add(slot.getSlotId());   // someone else took it a moment ago
                    continue;
                }

                // 6. issue the ticket
                long ticketId;
                try {
                    ticketId = tickets.insert(conn, vehicle.getId(), slot.getSlotId(), entryTime);
                } catch (SQLIntegrityConstraintViolationException e) {
                    // the unique "one active ticket per vehicle / slot" keys caught a race
                    throw new DuplicateVehicleException("Vehicle " + registration + " is already parked.");
                }
                ParkingSlot occupied = new ParkingSlot(slot.getSlotId(), slot.getSlotCode(), slot.getFloorId(),
                        slot.getFloorNumber(), slot.getFloorName(), slot.getSlotNumber(), slot.getSlotType(),
                        SlotStatus.OCCUPIED, registration, ticketId);
                return new ParkingTicket(ticketId, vehicle, occupied, entryTime, null, TicketStatus.ACTIVE,
                        null, null, null);
            }
            throw new SlotUnavailableException("The selected slot was just taken by another vehicle. Please try again.");
        });
    }

    private Vehicle findOrCreateVehicle(Connection conn, String registration, VehicleType type,
                                        String customerName, LocalDateTime now) throws SQLException, ParkingException {
        Optional<Vehicle> existing = vehicles.findByRegistration(conn, registration, true);
        if (existing.isPresent()) {
            Vehicle v = existing.get();
            if (v.getType() != type) {
                throw new InvalidVehicleException(registration + " is already registered as a "
                        + v.getType().getLabel().toUpperCase() + ", not a " + type.getLabel().toUpperCase() + ".");
            }
            if (customerName != null && !customerName.equals(v.getCustomerName())) {
                vehicles.updateCustomerName(conn, v.getId(), customerName);
                return VehicleFactory.create(type, v.getId(), registration, customerName, v.getCreatedAt());
            }
            return v;
        }
        try {
            return vehicles.insert(conn, VehicleFactory.create(type, registration, customerName), now);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateVehicleException("Vehicle " + registration
                    + " is being registered at another counter right now. Please try again.");
        }
    }

    private static String compatibleText(Vehicle v) {
        List<String> names = new ArrayList<>();
        v.getCompatibleSlotTypes().forEach(t -> names.add(t.name()));
        return String.join("/", names);
    }

    private static String cleanName(String raw) throws InvalidVehicleException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvalidVehicleException("Customer name must be at most " + MAX_NAME_LENGTH + " characters.");
        }
        return name;
    }

    // ================================================================== EXIT

    /**
     * Finds the ACTIVE ticket for a ticket code (e.g. PS-000042) or registration number
     * and calculates the bill as of now.
     */
    public ExitPreview quoteExit(String query) throws ParkingException {
        if (query == null || query.isBlank()) {
            throw new InvalidTicketException("Enter a ticket code (e.g. PS-000042) or a registration number.");
        }
        return tx.withConnection(conn -> {
            ParkingTicket ticket = findActiveTicket(conn, query.trim());
            BigDecimal rate = rateFor(conn, ticket.getVehicle().getType());
            BillQuote quote = billing.quote(ticket.getEntryTime(), maxTime(ticket.getEntryTime(), now()), rate);
            return new ExitPreview(ticket, quote);
        });
    }

    private ParkingTicket findActiveTicket(Connection conn, String query) throws SQLException, ParkingException {
        if (TicketCodes.looksLikeTicketCode(query)) {
            long id = TicketCodes.parse(query);
            ParkingTicket t = tickets.findById(conn, id, false).orElseThrow(() ->
                    new InvalidTicketException("No ticket " + TicketCodes.format(id) + " was found."));
            if (!t.isActive()) {
                throw new InvalidTicketException("Ticket " + t.getTicketCode() + " was already checked out on "
                        + t.getExitTimeText() + ".");
            }
            return t;
        }
        String registration = RegistrationValidator.normalize(query);
        if (!RegistrationValidator.isValid(registration)) {
            throw new InvalidTicketException("'" + query + "' is neither a ticket code (PS-000042) nor a valid "
                    + "registration number.");
        }
        Optional<ParkingTicket> active = tickets.findActiveByRegistration(conn, registration);
        if (active.isPresent()) {
            return active.get();
        }
        Optional<ParkingTicket> last = tickets.findLatestByRegistration(conn, registration);
        if (last.isPresent()) {
            throw new InvalidTicketException("Vehicle " + registration + " is not parked now. Its last visit ("
                    + last.get().getTicketCode() + ") was already checked out on " + last.get().getExitTimeText() + ".");
        }
        throw new InvalidTicketException("No parked vehicle with registration " + registration + " was found.");
    }

    /**
     * Completes a ticket: recalculates the bill on the server (never trusting the form),
     * validates the payment, records it, closes the ticket and frees the slot - atomically.
     *
     * @throws InvalidTicketException if the ticket does not exist or is already checked out
     * @throws com.parksmart.exception.PaymentException if the payment details are invalid
     */
    public Payment checkout(long ticketId, PaymentMethodType method, PaymentDetails details) throws ParkingException {
        if (method == null) {
            throw new com.parksmart.exception.PaymentException("Please choose a payment method.");
        }
        return tx.inTransaction(conn -> {
            // lock the ticket row: a second, simultaneous checkout waits here
            ParkingTicket ticket = tickets.findById(conn, ticketId, true).orElseThrow(() ->
                    new InvalidTicketException("No ticket " + TicketCodes.format(ticketId) + " was found."));
            if (!ticket.isActive()) {
                throw new InvalidTicketException("Ticket " + ticket.getTicketCode() + " was already checked out on "
                        + ticket.getExitTimeText() + ".");
            }

            LocalDateTime exitTime = maxTime(ticket.getEntryTime(), now());
            BigDecimal rate = rateFor(conn, ticket.getVehicle().getType());
            BillQuote bill = billing.quote(ticket.getEntryTime(), exitTime, rate);

            String reference = PaymentMethodFactory.forType(method).validateAndDescribe(details, bill.getAmount());

            Payment saved;
            try {
                saved = payments.insert(conn, new Payment(null, ticketId, bill.getAmount(), method, reference,
                        exitTime, "SUCCESS"));
            } catch (SQLIntegrityConstraintViolationException e) {
                throw new InvalidTicketException("Ticket " + ticket.getTicketCode() + " has already been paid.");
            }
            if (!tickets.complete(conn, ticketId, exitTime, bill.getBilledHours(), rate, bill.getAmount())) {
                throw new InvalidTicketException("Ticket " + ticket.getTicketCode() + " was already checked out.");
            }
            if (!slots.releaseSlot(conn, ticket.getSlot().getSlotId())) {
                // should never happen: slot status and ticket are always changed together
                throw new IllegalStateException("Slot " + ticket.getSlot().getSlotCode() + " was not OCCUPIED");
            }
            return saved;
        });
    }

    private BigDecimal rateFor(Connection conn, VehicleType type) throws SQLException {
        return rates.findById(conn, type)
                .orElseThrow(() -> new IllegalStateException("No parking rate configured for " + type))
                .getHourlyRate();
    }

    /** Guards against clock skew: exit can never be earlier than entry. */
    private static LocalDateTime maxTime(LocalDateTime a, LocalDateTime b) {
        return b.isBefore(a) ? a : b;
    }

    // ================================================================== LOOKUPS

    public ParkingTicket getTicket(long ticketId) throws ParkingException {
        return tx.withConnection(conn -> tickets.findById(conn, ticketId, false).orElseThrow(() ->
                new InvalidTicketException("No ticket " + TicketCodes.format(ticketId) + " was found.")));
    }

    public Receipt getReceipt(long ticketId) throws ParkingException {
        return tx.withConnection(conn -> {
            ParkingTicket ticket = tickets.findById(conn, ticketId, false).orElseThrow(() ->
                    new InvalidTicketException("No ticket " + TicketCodes.format(ticketId) + " was found."));
            Payment payment = payments.findByTicketId(conn, ticketId).orElseThrow(() ->
                    new InvalidTicketException("Ticket " + ticket.getTicketCode() + " has not been paid yet."));
            return new Receipt(ticket, payment);
        });
    }

    public List<ParkingFloor> getLayout() {
        return tx.read(slots::findLayout);
    }

    public Map<VehicleType, BigDecimal> getRates() {
        return tx.read(rates::findAllAsMap);
    }

    public Page<TicketRecord> searchRecords(RecordFilter filter, int page, int pageSize) {
        Page<TicketRecord> result = tx.read(conn -> tickets.search(conn, filter, page, pageSize));
        LocalDateTime now = now();
        result.getItems().forEach(r -> r.setReferenceTime(now));
        return result;
    }

    public List<TicketRecord> recentActivity(int limit) {
        List<TicketRecord> list = tx.read(conn -> tickets.findRecent(conn, limit));
        LocalDateTime now = now();
        list.forEach(r -> r.setReferenceTime(now));
        return list;
    }

    // ================================================================== MAINTENANCE

    /**
     * Puts an AVAILABLE slot under maintenance, or returns a MAINTENANCE slot to service.
     *
     * @return the slot code, for the confirmation message
     * @throws SlotUnavailableException if the slot is occupied or not in the expected state
     */
    public String setSlotMaintenance(int slotId, boolean enable) throws ParkingException {
        return tx.inTransaction(conn -> {
            ParkingSlot slot = slots.findById(conn, slotId).orElseThrow(() ->
                    new SlotUnavailableException("Slot #" + slotId + " does not exist."));
            if (slot.isOccupied()) {
                throw new SlotUnavailableException("Slot " + slot.getSlotCode()
                        + " is occupied. Check the vehicle out before changing maintenance status.");
            }
            if (!slots.setMaintenance(conn, slotId, enable)) {
                throw new SlotUnavailableException("Slot " + slot.getSlotCode() + " is already "
                        + (enable ? "under maintenance" : "available") + ".");
            }
            return slot.getSlotCode();
        });
    }
}
