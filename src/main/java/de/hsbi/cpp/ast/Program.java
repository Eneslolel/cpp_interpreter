package de.hsbi.cpp.ast;

import de.hsbi.cpp.ast.decl.*;

import java.util.List;
import java.util.ArrayList;

public class Program implements ASTNode {
    private final List<ClassDecl> classes;
    private final List<FunctionDecl> functions;
    private final FunctionDecl mainFunction;
    
    public Program(List<ClassDecl> classes, List<FunctionDecl> functions, FunctionDecl mainFunction) {
        this.classes = classes != null ? classes : new ArrayList<>();
        this.functions = functions != null ? functions : new ArrayList<>();
        this.mainFunction = mainFunction;
    }
    
    public List<ClassDecl> getClasses() { return classes; }
    public List<FunctionDecl> getFunctions() { return functions; }
    public FunctionDecl getMainFunction() { return mainFunction; }
    
    @Override
    public int getLine() { return 1; }
    
    @Override
    public int getColumn() { return 0; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitProgram(this);
    }
}
