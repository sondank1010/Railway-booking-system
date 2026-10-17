package dev.sondank.projectbackend.exception;

public class BookingAccessDeniedException extends RuntimeException {

    public BookingAccessDeniedException() {
        super("You do not have permission to view this booking");
    }
}