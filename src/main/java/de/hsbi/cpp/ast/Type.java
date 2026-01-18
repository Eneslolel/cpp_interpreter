package de.hsbi.cpp.ast;

import java.util.Objects;

public class Type {
    public enum Kind {
        INT, BOOL, CHAR, STRING, VOID, CLASS
    }
    
    private final Kind kind;
    private final String className; // only for CLASS type
    private final boolean isReference;
    
    private Type(Kind kind, String className, boolean isReference) {
        this.kind = kind;
        this.className = className;
        this.isReference = isReference;
    }
    
    public static Type intType() { return new Type(Kind.INT, null, false); }
    public static Type boolType() { return new Type(Kind.BOOL, null, false); }
    public static Type charType() { return new Type(Kind.CHAR, null, false); }
    public static Type stringType() { return new Type(Kind.STRING, null, false); }
    public static Type voidType() { return new Type(Kind.VOID, null, false); }
    public static Type classType(String name) { return new Type(Kind.CLASS, name, false); }
    
    public Type asReference() {
        return new Type(kind, className, true);
    }
    
    public Type asNonReference() {
        return new Type(kind, className, false);
    }
    
    public Kind getKind() { return kind; }
    public String getClassName() { return className; }
    public boolean isReference() { return isReference; }
    
    public boolean isPrimitive() {
        return kind == Kind.INT || kind == Kind.BOOL || kind == Kind.CHAR || kind == Kind.STRING;
    }
    
    public boolean isClass() {
        return kind == Kind.CLASS;
    }
    
    public boolean isVoid() {
        return kind == Kind.VOID;
    }
    
    public boolean isNumeric() {
        return kind == Kind.INT;
    }
    
    public boolean isComparable() {
        return kind == Kind.INT || kind == Kind.CHAR;
    }
    
    public boolean isEqualityComparable() {
        return kind == Kind.INT || kind == Kind.CHAR || kind == Kind.BOOL || kind == Kind.STRING;
    }
    
    /**
     * Check if this type is the same as another type (ignoring reference qualifier)
     */
    public boolean sameBaseType(Type other) {
        if (this.kind != other.kind) return false;
        if (this.kind == Kind.CLASS) {
            return Objects.equals(this.className, other.className);
        }
        return true;
    }
    
    /**
     * Check if this type matches another type exactly (including reference qualifier)
     */
    public boolean matches(Type other) {
        return sameBaseType(other) && this.isReference == other.isReference;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Type type = (Type) o;
        return isReference == type.isReference && kind == type.kind && Objects.equals(className, type.className);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(kind, className, isReference);
    }
    
    @Override
    public String toString() {
        String base = kind == Kind.CLASS ? className : kind.name().toLowerCase();
        return isReference ? base + "&" : base;
    }
}
