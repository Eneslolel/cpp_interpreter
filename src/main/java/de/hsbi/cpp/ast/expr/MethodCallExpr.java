package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.decl.MethodDecl;

import java.util.List;
import java.util.ArrayList;

public class MethodCallExpr extends Expr {
    private final Expr object;
    private final String methodName;
    private final List<Expr> arguments;
    private MethodDecl resolvedMethod; // set during semantic analysis
    private boolean useDynamicDispatch; // set during semantic analysis
    
    public MethodCallExpr(Expr object, String methodName, List<Expr> arguments, int line, int column) {
        super(line, column);
        this.object = object;
        this.methodName = methodName;
        this.arguments = arguments != null ? arguments : new ArrayList<>();
        this.isLValue = false;
        this.useDynamicDispatch = false;
    }
    
    public Expr getObject() { return object; }
    public String getMethodName() { return methodName; }
    public List<Expr> getArguments() { return arguments; }
    
    public MethodDecl getResolvedMethod() { return resolvedMethod; }
    public void setResolvedMethod(MethodDecl method) { this.resolvedMethod = method; }
    
    public boolean useDynamicDispatch() { return useDynamicDispatch; }
    public void setUseDynamicDispatch(boolean value) { this.useDynamicDispatch = value; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitMethodCallExpr(this);
    }
}
