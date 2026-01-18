package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.decl.FunctionDecl;

import java.util.List;
import java.util.ArrayList;

public class CallExpr extends Expr {
    private final String functionName;
    private final List<Expr> arguments;
    private FunctionDecl resolvedFunction; // set during semantic analysis
    
    public CallExpr(String functionName, List<Expr> arguments, int line, int column) {
        super(line, column);
        this.functionName = functionName;
        this.arguments = arguments != null ? arguments : new ArrayList<>();
        this.isLValue = false;
    }
    
    public String getFunctionName() { return functionName; }
    public List<Expr> getArguments() { return arguments; }
    
    public FunctionDecl getResolvedFunction() { return resolvedFunction; }
    public void setResolvedFunction(FunctionDecl func) { this.resolvedFunction = func; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitCallExpr(this);
    }
}
