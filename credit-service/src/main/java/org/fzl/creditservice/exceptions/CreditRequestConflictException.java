package org.fzl.creditservice.exceptions;

public class CreditRequestConflictException extends RuntimeException{
    public CreditRequestConflictException(String message){
        super(message);
    }
}
