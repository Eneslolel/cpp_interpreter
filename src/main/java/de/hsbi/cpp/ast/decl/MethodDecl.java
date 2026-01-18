package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;
import de.hsbi.cpp.ast.stmt.BlockStmt;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

public class MethodDecl extends Decl {
    private final Type returnType;
    private final List<Parameter> parameters;
    private final BlockStmt body;
    private final boolean isVirtual;
    private boolean isInheritedVirtual; // set during semantic analysis
    
    public MethodDecl(String name, Type returnType, List<Parameter> parameters, BlockStmt body, boolean isVirtual, int line, int column) {
        super(name, line, column);
        this.returnType = returnType;
        this.parameters = parameters != null ? parameters : new ArrayList<>();
        this.body = body;
        this.isVirtual = isVirtual;
        this.isInheritedVirtual = false;
    }
    
    public Type getReturnType() { return returnType; }
    public List<Parameter> getParameters() { return parameters; }
    public BlockStmt getBody() { return body; }
    public boolean isVirtual() { return isVirtual || isInheritedVirtual; }
    public boolean isDeclaredVirtual() { return isVirtual; }
    
    public void setInheritedVirtual(boolean value) {
        this.isInheritedVirtual = value;
    }
    
    /**
     * Returns the method signature for overload resolution
     * Format: name(type1,type2,...)
     */
    public String getSignature() {
        String paramTypes = parameters.stream()
            .map(p -> p.getType().toString())
            .collect(Collectors.joining(","));
        return name + "(" + paramTypes + ")";
    }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitMethodDecl(this);
    }
}
