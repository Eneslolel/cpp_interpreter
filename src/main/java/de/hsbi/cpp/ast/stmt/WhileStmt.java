package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.expr.Expr;

public class WhileStmt extends Stmt {
    private final Expr condition;
    private final Stmt body;
    
    public WhileStmt(Expr condition, Stmt body, int line, int column) {
        super(line, column);
        this.condition = condition;
        this.body = body;
    }
    
    public Expr getCondition() { return condition; }
    public Stmt getBody() { return body; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitWhileStmt(this);
    }
}
