package com.vinsguru.students.exceptions;

public class InvalidQueryParameterException extends RuntimeException {

    public InvalidQueryParameterException(String parameter) {
        super("Parameter " + parameter + " must be provided only once");
    }
}
