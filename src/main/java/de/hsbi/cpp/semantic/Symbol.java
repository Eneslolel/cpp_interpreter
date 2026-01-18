package de.hsbi.cpp.semantic;

import de.hsbi.cpp.ast.Type;

public class Symbol {
    public enum Kind {
        VARIABLE, FUNCTION, CLASS
    }
    
    private final String name;
    private final Kind kind;
    private final Type type;
    private final boolean isReference;
    private final Object declaration; // The AST node for this symbol
    
    public Symbol(String name, Kind kind, Type type, boolean isReference, Object declaration) {
        this.name = name;
        this.kind = kind;
        this.type = type;
        this.isReference = isReference;
        this.declaration = declaration;
    }
    
    public String getName() { return name; }
    public Kind getKind() { return kind; }
    public Type getType() { return type; }
    public boolean isReference() { return isReference; }
    public Object getDeclaration() { return declaration; }
    
    @Override
    public String toString() {
        return "Symbol{" + kind + " " + name + ": " + type + (isReference ? "&" : "") + "}";
    }
}
