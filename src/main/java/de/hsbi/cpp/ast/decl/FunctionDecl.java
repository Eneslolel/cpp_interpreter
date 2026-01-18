package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;
import de.hsbi.cpp.ast.stmt.BlockStmt;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

public class FunctionDecl extends Decl {
    private final Type returnType;
    private final List<Parameter> parameters;
    private final BlockStmt body;
    private final boolean isMain;
    
    public FunctionDecl(String name, Type returnType, List<Parameter> parameters, BlockStmt body, boolean isMain, int line, int column) {
        super(name, line, column);
        this.returnType = returnType;
        this.parameters = parameters != null ? parameters : new ArrayList<>();
        this.body = body;
        this.isMain = isMain;
    }
    
    public Type getReturnType() { return returnType; }
    public List<Parameter> getParameters() { return parameters; }
    public BlockStmt getBody() { return body; }
    public boolean isMain() { return isMain; }
    
    /**
     * Returns the function signature for overload resolution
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
        return visitor.visitFunctionDecl(this);
    }
}
