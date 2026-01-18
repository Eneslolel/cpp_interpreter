package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTNode;

public abstract class Stmt implements ASTNode {
    protected final int line;
    protected final int column;
    
    public Stmt(int line, int column) {
        this.line = line;
        this.column = column;
    }
    
    @Override
    public int getLine() { return line; }
    
    @Override
    public int getColumn() { return column; }
}
