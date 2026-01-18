package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.expr.Expr;

public class IfStmt extends Stmt {
    private final Expr condition;
    private final Stmt thenBranch;
    private final Stmt elseBranch; // can be null
    
    public IfStmt(Expr condition, Stmt thenBranch, Stmt elseBranch, int line, int column) {
        super(line, column);
        this.condition = condition;
        this.thenBranch = thenBranch;
        this.elseBranch = elseBranch;
    }
    
    public Expr getCondition() { return condition; }
    public Stmt getThenBranch() { return thenBranch; }
    public Stmt getElseBranch() { return elseBranch; }
    public boolean hasElseBranch() { return elseBranch != null; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitIfStmt(this);
    }
}
