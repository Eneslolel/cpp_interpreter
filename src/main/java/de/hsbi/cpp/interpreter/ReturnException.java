package de.hsbi.cpp.interpreter;

import de.hsbi.cpp.runtime.RuntimeValue;

public class ReturnException extends RuntimeException {
    private final RuntimeValue value;
    
    public ReturnException(RuntimeValue value) {
        super("Return");
        this.value = value;
    }
    
    public RuntimeValue getValue() {
        return value;
    }
}
