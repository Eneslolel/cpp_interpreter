package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;
import de.hsbi.cpp.ast.expr.Expr;

public class VarDeclStmt extends Stmt {
    private final String name;
    private final Type type;
    private final boolean isReference;
    private final Expr initializer; // can be null
    
    public VarDeclStmt(String name, Type type, boolean isReference, Expr initializer, int line, int column) {
        super(line, column);
        this.name = name;
        this.type = isReference ? type.asReference() : type;
        this.isReference = isReference;
        this.initializer = initializer;
    }
    
    public String getName() { return name; }
    public Type getType() { return type; }
    public boolean isReference() { return isReference; }
    public Expr getInitializer() { return initializer; }
    public boolean hasInitializer() { return initializer != null; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitVarDeclStmt(this);
    }
}
