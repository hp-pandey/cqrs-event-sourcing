package com.hppandey.cqrs.eventstore;

public class ConcurrencyException extends RuntimeException {
    public ConcurrencyException(String msg) { super(msg); }
}
