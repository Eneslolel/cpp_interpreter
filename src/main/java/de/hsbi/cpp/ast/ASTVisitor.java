package de.hsbi.cpp.ast;

import de.hsbi.cpp.ast.expr.*;
import de.hsbi.cpp.ast.stmt.*;
import de.hsbi.cpp.ast.decl.*;

public interface ASTVisitor<T> {
    // Program
    T visitProgram(Program node);
    
    // Declarations
    T visitClassDecl(ClassDecl node);
    T visitFunctionDecl(FunctionDecl node);
    T visitMethodDecl(MethodDecl node);
    T visitConstructorDecl(ConstructorDecl node);
    T visitFieldDecl(FieldDecl node);
    T visitParameter(Parameter node);
    
    // Statements
    T visitBlockStmt(BlockStmt node);
    T visitVarDeclStmt(VarDeclStmt node);
    T visitIfStmt(IfStmt node);
    T visitWhileStmt(WhileStmt node);
    T visitReturnStmt(ReturnStmt node);
    T visitExprStmt(ExprStmt node);
    
    // Expressions
    T visitBinaryExpr(BinaryExpr node);
    T visitUnaryExpr(UnaryExpr node);
    T visitLiteralExpr(LiteralExpr node);
    T visitIdentifierExpr(IdentifierExpr node);
    T visitAssignExpr(AssignExpr node);
    T visitCallExpr(CallExpr node);
    T visitMemberAccessExpr(MemberAccessExpr node);
    T visitMethodCallExpr(MethodCallExpr node);
    T visitConstructorCallExpr(ConstructorCallExpr node);
}
