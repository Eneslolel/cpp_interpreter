package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.expr.Expr;

public class ReturnStmt extends Stmt {
    private final Expr value; // can be null for void return
    
    public ReturnStmt(Expr value, int line, int column) {
        super(line, column);
        this.value = value;
    }
    
    public Expr getValue() { return value; }
    public boolean hasValue() { return value != null; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitReturnStmt(this);
    }
}
