package org.fzl.creditservice.exceptions;

public class InvalidCreditRequestException extends RuntimeException{
    public InvalidCreditRequestException(String message){
        super(message);
    }
}
