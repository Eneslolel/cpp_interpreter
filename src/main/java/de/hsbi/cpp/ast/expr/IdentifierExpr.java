package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;

public class IdentifierExpr extends Expr {
    private final String name;
    
    public IdentifierExpr(String name, int line, int column) {
        super(line, column);
        this.name = name;
        this.isLValue = true; // Variables are always l-values
    }
    
    public String getName() { return name; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitIdentifierExpr(this);
    }
}
