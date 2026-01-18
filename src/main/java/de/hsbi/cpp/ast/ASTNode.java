package de.hsbi.cpp.ast;

public interface ASTNode {
    int getLine();
    int getColumn();
    <T> T accept(ASTVisitor<T> visitor);
}
