package de.hsbi.cpp.semantic;

public class SemanticError extends RuntimeException {
    private final int line;
    private final int column;
    
    public SemanticError(String message, int line, int column) {
        super(message);
        this.line = line;
        this.column = column;
    }
    
    public int getLine() { return line; }
    public int getColumn() { return column; }
    
    @Override
    public String getMessage() {
        return "Semantic error at line " + line + ", column " + column + ": " + super.getMessage();
    }
}
