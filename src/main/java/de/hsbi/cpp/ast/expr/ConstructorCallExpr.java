package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.decl.ConstructorDecl;
import de.hsbi.cpp.ast.decl.ClassDecl;

import java.util.List;
import java.util.ArrayList;

public class ConstructorCallExpr extends Expr {
    private final String className;
    private final List<Expr> arguments;
    private ConstructorDecl resolvedConstructor; // set during semantic analysis
    private ClassDecl resolvedClass; // set during semantic analysis
    
    public ConstructorCallExpr(String className, List<Expr> arguments, int line, int column) {
        super(line, column);
        this.className = className;
        this.arguments = arguments != null ? arguments : new ArrayList<>();
        this.isLValue = false;
    }
    
    public String getClassName() { return className; }
    public List<Expr> getArguments() { return arguments; }
    
    public ConstructorDecl getResolvedConstructor() { return resolvedConstructor; }
    public void setResolvedConstructor(ConstructorDecl ctor) { this.resolvedConstructor = ctor; }
    
    public ClassDecl getResolvedClass() { return resolvedClass; }
    public void setResolvedClass(ClassDecl cls) { this.resolvedClass = cls; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitConstructorCallExpr(this);
    }
}
