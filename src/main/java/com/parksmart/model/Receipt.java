package com.parksmart.model;

/** A completed ticket together with its payment, for the printable receipt. */
public class Receipt {

    private final ParkingTicket ticket;
    private final Payment payment;

    public Receipt(ParkingTicket ticket, Payment payment) {
        this.ticket = ticket;
        this.payment = payment;
    }

    public ParkingTicket getTicket() {
        return ticket;
    }

    public Payment getPayment() {
        return payment;
    }
}
