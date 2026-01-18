package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTNode;

public abstract class Decl implements ASTNode {
    protected final String name;
    protected final int line;
    protected final int column;
    
    public Decl(String name, int line, int column) {
        this.name = name;
        this.line = line;
        this.column = column;
    }
    
    public String getName() { return name; }
    
    @Override
    public int getLine() { return line; }
    
    @Override
    public int getColumn() { return column; }
}
