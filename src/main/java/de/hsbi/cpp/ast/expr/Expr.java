package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTNode;
import de.hsbi.cpp.ast.Type;

public abstract class Expr implements ASTNode {
    protected final int line;
    protected final int column;
    protected Type resolvedType; // set during semantic analysis
    protected boolean isLValue = false; // set during semantic analysis
    
    public Expr(int line, int column) {
        this.line = line;
        this.column = column;
    }
    
    @Override
    public int getLine() { return line; }
    
    @Override
    public int getColumn() { return column; }
    
    public Type getResolvedType() { return resolvedType; }
    public void setResolvedType(Type type) { this.resolvedType = type; }
    
    public boolean isLValue() { return isLValue; }
    public void setLValue(boolean lValue) { this.isLValue = lValue; }
}
