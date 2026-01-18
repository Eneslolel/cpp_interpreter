package de.hsbi.cpp.interpreter;

public class RuntimeError extends RuntimeException {
    private final int line;
    private final int column;
    
    public RuntimeError(String message, int line, int column) {
        super(message);
        this.line = line;
        this.column = column;
    }
    
    public int getLine() { return line; }
    public int getColumn() { return column; }
    
    @Override
    public String getMessage() {
        return "Runtime error at line " + line + ", column " + column + ": " + super.getMessage();
    }
}
