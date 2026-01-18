package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;

public class FieldDecl extends Decl {
    private final Type type;
    
    public FieldDecl(String name, Type type, int line, int column) {
        super(name, line, column);
        this.type = type;
    }
    
    public Type getType() { return type; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitFieldDecl(this);
    }
}
