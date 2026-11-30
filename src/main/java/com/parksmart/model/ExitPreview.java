package com.parksmart.model;

/**
 * What the exit page shows before payment: the ACTIVE ticket and its bill
 * calculated "as of now". The amount is recomputed again on the server at checkout.
 */
public class ExitPreview {

    private final ParkingTicket ticket;
    private final BillQuote quote;

    public ExitPreview(ParkingTicket ticket, BillQuote quote) {
        this.ticket = ticket;
        this.quote = quote;
    }

    public ParkingTicket getTicket() {
        return ticket;
    }

    public BillQuote getQuote() {
        return quote;
    }
}
