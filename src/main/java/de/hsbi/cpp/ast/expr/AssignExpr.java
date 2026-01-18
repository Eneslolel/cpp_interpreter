package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;

public class AssignExpr extends Expr {
    private final Expr target;
    private final Expr value;
    
    public AssignExpr(Expr target, Expr value, int line, int column) {
        super(line, column);
        this.target = target;
        this.value = value;
        this.isLValue = false; // Assignment result is an r-value
    }
    
    public Expr getTarget() { return target; }
    public Expr getValue() { return value; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitAssignExpr(this);
    }
}
