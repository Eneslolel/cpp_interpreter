package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;

public class Parameter extends Decl {
    private final Type type;
    private final boolean isReference;
    
    public Parameter(String name, Type type, boolean isReference, int line, int column) {
        super(name, line, column);
        this.type = isReference ? type.asReference() : type;
        this.isReference = isReference;
    }
    
    public Type getType() { return type; }
    public boolean isReference() { return isReference; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitParameter(this);
    }
}
