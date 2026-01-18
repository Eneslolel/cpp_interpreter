package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.stmt.BlockStmt;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

public class ConstructorDecl extends Decl {
    private final List<Parameter> parameters;
    private final BlockStmt body;
    
    public ConstructorDecl(String name, List<Parameter> parameters, BlockStmt body, int line, int column) {
        super(name, line, column);
        this.parameters = parameters != null ? parameters : new ArrayList<>();
        this.body = body;
    }
    
    public List<Parameter> getParameters() { return parameters; }
    public BlockStmt getBody() { return body; }
    
    /**
     * Returns the constructor signature for overload resolution
     * Format: name(type1,type2,...)
     */
    public String getSignature() {
        String paramTypes = parameters.stream()
            .map(p -> p.getType().toString())
            .collect(Collectors.joining(","));
        return name + "(" + paramTypes + ")";
    }
    
    public boolean isDefault() {
        return parameters.isEmpty();
    }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitConstructorDecl(this);
    }
}
