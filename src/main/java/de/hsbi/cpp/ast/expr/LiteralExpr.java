package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;

public class LiteralExpr extends Expr {
    public enum Kind {
        INT, BOOL, CHAR, STRING
    }
    
    private final Kind kind;
    private final Object value;
    
    public LiteralExpr(Kind kind, Object value, int line, int column) {
        super(line, column);
        this.kind = kind;
        this.value = value;
        this.isLValue = false;
        
        // Set resolved type based on kind
        switch (kind) {
            case INT: this.resolvedType = Type.intType(); break;
            case BOOL: this.resolvedType = Type.boolType(); break;
            case CHAR: this.resolvedType = Type.charType(); break;
            case STRING: this.resolvedType = Type.stringType(); break;
        }
    }
    
    public Kind getKind() { return kind; }
    public Object getValue() { return value; }
    
    public int getIntValue() { return (Integer) value; }
    public boolean getBoolValue() { return (Boolean) value; }
    public char getCharValue() { return (Character) value; }
    public String getStringValue() { return (String) value; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitLiteralExpr(this);
    }
}
