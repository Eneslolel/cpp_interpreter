package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.expr.Expr;

public class ExprStmt extends Stmt {
    private final Expr expression;
    
    public ExprStmt(Expr expression, int line, int column) {
        super(line, column);
        this.expression = expression;
    }
    
    public Expr getExpression() { return expression; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitExprStmt(this);
    }
}
