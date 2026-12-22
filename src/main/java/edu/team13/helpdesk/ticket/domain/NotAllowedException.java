package edu.team13.helpdesk.ticket.domain;

public class NotAllowedException extends RuntimeException {

    public NotAllowedException(String message) {
        super(message);
    }
}
