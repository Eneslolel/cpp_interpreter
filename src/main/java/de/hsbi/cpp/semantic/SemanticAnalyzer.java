package de.hsbi.cpp.semantic;

import de.hsbi.cpp.ast.*;
import de.hsbi.cpp.ast.decl.*;
import de.hsbi.cpp.ast.stmt.*;
import de.hsbi.cpp.ast.expr.*;

import java.util.*;

public class SemanticAnalyzer implements ASTVisitor<Type> {
    private Scope globalScope;
    private Scope currentScope;
    private ClassDecl currentClass; // null when not in a class
    private Type currentReturnType; // for checking return statements
    private boolean inREPL = false;
    
    public SemanticAnalyzer() {
        this.globalScope = new Scope(null, "global");
        this.currentScope = globalScope;
        registerBuiltins();
    }
    
    public SemanticAnalyzer(Scope globalScope) {
        this.globalScope = globalScope;
        this.currentScope = globalScope;
    }
    
    public void setREPLMode(boolean replMode) {
        this.inREPL = replMode;
    }
    
    private void registerBuiltins() {
        // Register built-in print functions
        registerBuiltin("print_int", Type.voidType(), Type.intType());
        registerBuiltin("print_bool", Type.voidType(), Type.boolType());
        registerBuiltin("print_char", Type.voidType(), Type.charType());
        registerBuiltin("print_string", Type.voidType(), Type.stringType());
    }
    
    private void registerBuiltin(String name, Type returnType, Type paramType) {
        List<Parameter> params = new ArrayList<>();
        params.add(new Parameter("v", paramType, false, 0, 0));
        FunctionDecl func = new FunctionDecl(name, returnType, params, null, false, 0, 0);
        globalScope.defineFunction(func);
    }
    
    public Scope getGlobalScope() {
        return globalScope;
    }
    
    public void analyze(Program program) {
        // Multi-pass analysis for define-after-use support
        
        // Pass 1: Register all classes (names only)
        for (ClassDecl cls : program.getClasses()) {
            if (!globalScope.defineClass(cls)) {
                throw new SemanticError("Class '" + cls.getName() + "' already defined", 
                                       cls.getLine(), cls.getColumn());
            }
        }
        
        // Pass 2: Resolve class hierarchy
        for (ClassDecl cls : program.getClasses()) {
            resolveClassHierarchy(cls);
        }
        
        // Pass 3: Initialize class fields and methods
        for (ClassDecl cls : program.getClasses()) {
            cls.initializeResolved();
        }
        
        // Pass 4: Register all functions
        for (FunctionDecl func : program.getFunctions()) {
            if (!globalScope.defineFunction(func)) {
                throw new SemanticError("Function '" + func.getSignature() + "' already defined", 
                                       func.getLine(), func.getColumn());
            }
        }
        if (program.getMainFunction() != null) {
            if (!globalScope.defineFunction(program.getMainFunction())) {
                throw new SemanticError("main() already defined", 
                                       program.getMainFunction().getLine(), 
                                       program.getMainFunction().getColumn());
            }
        }
        
        // Pass 5: Analyze class members
        for (ClassDecl cls : program.getClasses()) {
            visitClassDecl(cls);
        }
        
        // Pass 6: Analyze function bodies
        for (FunctionDecl func : program.getFunctions()) {
            visitFunctionDecl(func);
        }
        
        // Pass 7: Analyze main function
        if (program.getMainFunction() != null) {
            visitFunctionDecl(program.getMainFunction());
        }
    }
    
    public void analyzeREPL(Stmt stmt, Scope sessionScope) {
        this.currentScope = sessionScope;
        this.inREPL = true;
        visit(stmt);
    }
    
    public void analyzeFunctionREPL(FunctionDecl func) {
        this.inREPL = true;
        if (!globalScope.defineFunction(func)) {
            throw new SemanticError("Function '" + func.getSignature() + "' already defined", 
                                   func.getLine(), func.getColumn());
        }
        visitFunctionDecl(func);
    }
    
    public void analyzeClassREPL(ClassDecl cls) {
        this.inREPL = true;
        if (!globalScope.defineClass(cls)) {
            throw new SemanticError("Class '" + cls.getName() + "' already defined", 
                                   cls.getLine(), cls.getColumn());
        }
        resolveClassHierarchy(cls);
        cls.initializeResolved();
        visitClassDecl(cls);
    }
    
    private void resolveClassHierarchy(ClassDecl cls) {
        if (cls.hasBaseClass()) {
            ClassDecl base = globalScope.lookupClass(cls.getBaseName());
            if (base == null) {
                throw new SemanticError("Base class '" + cls.getBaseName() + "' not found", 
                                       cls.getLine(), cls.getColumn());
            }
            
            // Check for cycles
            ClassDecl current = base;
            while (current != null) {
                if (current.getName().equals(cls.getName())) {
                    throw new SemanticError("Circular inheritance detected for class '" + cls.getName() + "'", 
                                           cls.getLine(), cls.getColumn());
                }
                current = current.getBaseClass();
            }
            
            cls.setBaseClass(base);
        }
    }
    
    private Type visit(ASTNode node) {
        return node.accept(this);
    }
    
    @Override
    public Type visitProgram(Program node) {
        analyze(node);
        return null;
    }
    
    @Override
    public Type visitClassDecl(ClassDecl node) {
        currentClass = node;
        
        // Check constructors
        for (ConstructorDecl ctor : node.getConstructors()) {
            if (!ctor.getName().equals(node.getName())) {
                throw new SemanticError("Constructor name must match class name", 
                                       ctor.getLine(), ctor.getColumn());
            }
            visitConstructorDecl(ctor);
        }
        
        // Check methods
        for (MethodDecl method : node.getMethods()) {
            visitMethodDecl(method);
        }
        
        currentClass = null;
        return null;
    }
    
    @Override
    public Type visitFunctionDecl(FunctionDecl node) {
        currentReturnType = node.getReturnType();
        
        Scope funcScope = new Scope(currentScope, "function:" + node.getName());
        currentScope = funcScope;
        
        // Add parameters to scope
        for (Parameter param : node.getParameters()) {
            if (!currentScope.defineVariable(param.getName(), param.getType(), 
                                            param.isReference(), param)) {
                throw new SemanticError("Duplicate parameter '" + param.getName() + "'", 
                                       param.getLine(), param.getColumn());
            }
        }
        
        // Analyze body
        if (node.getBody() != null) {
            visitBlockStmtWithoutNewScope(node.getBody());
        }
        
        currentScope = funcScope.getParent();
        currentReturnType = null;
        return null;
    }
    
    @Override
    public Type visitMethodDecl(MethodDecl node) {
        currentReturnType = node.getReturnType();
        
        Scope methodScope = new Scope(globalScope, "method:" + node.getName());
        currentScope = methodScope;
        
        // Add parameters to scope
        for (Parameter param : node.getParameters()) {
            if (!currentScope.defineVariable(param.getName(), param.getType(), 
                                            param.isReference(), param)) {
                throw new SemanticError("Duplicate parameter '" + param.getName() + "'", 
                                       param.getLine(), param.getColumn());
            }
        }
        
        // Check for shadowing of fields by parameters
        for (Parameter param : node.getParameters()) {
            if (currentClass.getField(param.getName()) != null) {
                throw new SemanticError("Parameter '" + param.getName() + "' shadows field", 
                                       param.getLine(), param.getColumn());
            }
        }
        
        // Analyze body
        if (node.getBody() != null) {
            visitBlockStmtWithoutNewScope(node.getBody());
        }
        
        currentScope = globalScope;
        currentReturnType = null;
        return null;
    }
    
    @Override
    public Type visitConstructorDecl(ConstructorDecl node) {
        currentReturnType = Type.voidType();
        
        Scope ctorScope = new Scope(globalScope, "constructor:" + node.getName());
        currentScope = ctorScope;
        
        // Add parameters to scope
        for (Parameter param : node.getParameters()) {
            if (!currentScope.defineVariable(param.getName(), param.getType(), 
                                            param.isReference(), param)) {
                throw new SemanticError("Duplicate parameter '" + param.getName() + "'", 
                                       param.getLine(), param.getColumn());
            }
        }
        
        // Check for shadowing of fields by parameters
        for (Parameter param : node.getParameters()) {
            if (currentClass.getField(param.getName()) != null) {
                throw new SemanticError("Parameter '" + param.getName() + "' shadows field", 
                                       param.getLine(), param.getColumn());
            }
        }
        
        // Analyze body
        if (node.getBody() != null) {
            visitBlockStmtWithoutNewScope(node.getBody());
        }
        
        currentScope = globalScope;
        currentReturnType = null;
        return null;
    }
    
    @Override
    public Type visitFieldDecl(FieldDecl node) {
        // Check that the type is valid
        Type type = node.getType();
        if (type.isClass()) {
            ClassDecl cls = globalScope.lookupClass(type.getClassName());
            if (cls == null) {
                throw new SemanticError("Unknown class type '" + type.getClassName() + "'", 
                                       node.getLine(), node.getColumn());
            }
        }
        return type;
    }
    
    @Override
    public Type visitParameter(Parameter node) {
        return node.getType();
    }
    
    @Override
    public Type visitBlockStmt(BlockStmt node) {
        Scope blockScope = new Scope(currentScope, "block");
        currentScope = blockScope;
        
        for (Stmt stmt : node.getStatements()) {
            visit(stmt);
        }
        
        currentScope = blockScope.getParent();
        return null;
    }
    
    private void visitBlockStmtWithoutNewScope(BlockStmt node) {
        for (Stmt stmt : node.getStatements()) {
            visit(stmt);
        }
    }
    
    @Override
    public Type visitVarDeclStmt(VarDeclStmt node) {
        Type type = node.getType();
        
        // Check that the type is valid
        if (type.asNonReference().isClass()) {
            ClassDecl cls = globalScope.lookupClass(type.asNonReference().getClassName());
            if (cls == null) {
                throw new SemanticError("Unknown class type '" + type.asNonReference().getClassName() + "'", 
                                       node.getLine(), node.getColumn());
            }
        }
        
        // References must be initialized
        if (node.isReference() && !node.hasInitializer()) {
            throw new SemanticError("Reference '" + node.getName() + "' must be initialized", 
                                   node.getLine(), node.getColumn());
        }
        
        // Check initializer
        if (node.hasInitializer()) {
            Type initType = visit(node.getInitializer());
            
            // Reference initialization requires an l-value
            if (node.isReference()) {
                if (!node.getInitializer().isLValue()) {
                    throw new SemanticError("Cannot bind reference to r-value", 
                                           node.getLine(), node.getColumn());
                }
            }
            
            // Type must match (with slicing allowed for class types)
            if (!typesCompatible(type.asNonReference(), initType.asNonReference(), node)) {
                throw new SemanticError("Type mismatch: cannot initialize '" + type + "' with '" + initType + "'", 
                                       node.getLine(), node.getColumn());
            }
        }
        
        // Check for shadowing of fields in methods
        if (currentClass != null && currentClass.getField(node.getName()) != null) {
            throw new SemanticError("Variable '" + node.getName() + "' shadows field", 
                                   node.getLine(), node.getColumn());
        }
        
        // Add to scope
        if (!currentScope.defineVariable(node.getName(), type, node.isReference(), node)) {
            throw new SemanticError("Variable '" + node.getName() + "' already defined in this scope", 
                                   node.getLine(), node.getColumn());
        }
        
        return null;
    }
    
    private boolean typesCompatible(Type target, Type source, ASTNode node) {
        if (target.sameBaseType(source)) {
            return true;
        }
        
        // Slicing: derived class can be assigned to base class
        if (target.isClass() && source.isClass()) {
            ClassDecl targetClass = globalScope.lookupClass(target.getClassName());
            ClassDecl sourceClass = globalScope.lookupClass(source.getClassName());
            if (targetClass != null && sourceClass != null) {
                return sourceClass.isSubclassOf(targetClass);
            }
        }
        
        return false;
    }
    
    @Override
    public Type visitIfStmt(IfStmt node) {
        Type condType = visit(node.getCondition());
        // Implicit conversion to bool is allowed
        if (!canConvertToBool(condType)) {
            throw new SemanticError("Condition must be convertible to bool", 
                                   node.getLine(), node.getColumn());
        }
        
        visit(node.getThenBranch());
        if (node.hasElseBranch()) {
            visit(node.getElseBranch());
        }
        
        return null;
    }
    
    @Override
    public Type visitWhileStmt(WhileStmt node) {
        Type condType = visit(node.getCondition());
        // Implicit conversion to bool is allowed
        if (!canConvertToBool(condType)) {
            throw new SemanticError("Condition must be convertible to bool", 
                                   node.getLine(), node.getColumn());
        }
        
        visit(node.getBody());
        return null;
    }
    
    private boolean canConvertToBool(Type type) {
        type = type.asNonReference();
        return type.getKind() == Type.Kind.BOOL ||
               type.getKind() == Type.Kind.INT ||
               type.getKind() == Type.Kind.CHAR ||
               type.getKind() == Type.Kind.STRING;
    }
    
    @Override
    public Type visitReturnStmt(ReturnStmt node) {
        if (currentReturnType == null) {
            throw new SemanticError("Return statement outside of function", 
                                   node.getLine(), node.getColumn());
        }
        
        if (node.hasValue()) {
            if (currentReturnType.isVoid()) {
                throw new SemanticError("Cannot return a value from void function", 
                                       node.getLine(), node.getColumn());
            }
            Type valueType = visit(node.getValue());
            if (!typesCompatible(currentReturnType, valueType.asNonReference(), node)) {
                throw new SemanticError("Return type mismatch: expected '" + currentReturnType + 
                                       "', got '" + valueType + "'", 
                                       node.getLine(), node.getColumn());
            }
        } else {
            // return without value - only allowed in void functions or main
            // We'll be lenient here
        }
        
        return null;
    }
    
    @Override
    public Type visitExprStmt(ExprStmt node) {
        visit(node.getExpression());
        return null;
    }
    
    @Override
    public Type visitBinaryExpr(BinaryExpr node) {
        Type leftType = visit(node.getLeft());
        Type rightType = visit(node.getRight());
        
        // Remove reference qualifiers for comparison
        leftType = leftType.asNonReference();
        rightType = rightType.asNonReference();
        
        BinaryExpr.Operator op = node.getOperator();
        
        if (node.isArithmetic()) {
            // Arithmetic only for int
            if (!leftType.isNumeric() || !rightType.isNumeric()) {
                throw new SemanticError("Arithmetic operators require int operands", 
                                       node.getLine(), node.getColumn());
            }
            node.setResolvedType(Type.intType());
            return Type.intType();
        }
        
        if (node.isComparison()) {
            // Comparison for int and char
            if (!leftType.isComparable() || !rightType.isComparable()) {
                throw new SemanticError("Comparison operators require int or char operands", 
                                       node.getLine(), node.getColumn());
            }
            if (!leftType.sameBaseType(rightType)) {
                throw new SemanticError("Comparison requires operands of the same type", 
                                       node.getLine(), node.getColumn());
            }
            node.setResolvedType(Type.boolType());
            return Type.boolType();
        }
        
        if (node.isEquality()) {
            // Equality for int, char, bool, string
            if (!leftType.sameBaseType(rightType)) {
                throw new SemanticError("Equality comparison requires operands of the same type", 
                                       node.getLine(), node.getColumn());
            }
            if (!leftType.isEqualityComparable()) {
                throw new SemanticError("Equality operators require primitive operands", 
                                       node.getLine(), node.getColumn());
            }
            node.setResolvedType(Type.boolType());
            return Type.boolType();
        }
        
        if (node.isLogical()) {
            // Logical only for bool (or types convertible to bool)
            if (!canConvertToBool(leftType) || !canConvertToBool(rightType)) {
                throw new SemanticError("Logical operators require bool operands", 
                                       node.getLine(), node.getColumn());
            }
            node.setResolvedType(Type.boolType());
            return Type.boolType();
        }
        
        throw new SemanticError("Unknown binary operator", node.getLine(), node.getColumn());
    }
    
    @Override
    public Type visitUnaryExpr(UnaryExpr node) {
        Type operandType = visit(node.getOperand());
        operandType = operandType.asNonReference();
        
        UnaryExpr.Operator op = node.getOperator();
        
        if (op == UnaryExpr.Operator.PLUS || op == UnaryExpr.Operator.MINUS) {
            if (!operandType.isNumeric()) {
                throw new SemanticError("Unary +/- requires int operand", 
                                       node.getLine(), node.getColumn());
            }
            node.setResolvedType(Type.intType());
            return Type.intType();
        }
        
        if (op == UnaryExpr.Operator.NOT) {
            if (operandType.getKind() != Type.Kind.BOOL) {
                throw new SemanticError("Unary ! requires bool operand", 
                                       node.getLine(), node.getColumn());
            }
            node.setResolvedType(Type.boolType());
            return Type.boolType();
        }
        
        throw new SemanticError("Unknown unary operator", node.getLine(), node.getColumn());
    }
    
    @Override
    public Type visitLiteralExpr(LiteralExpr node) {
        return node.getResolvedType();
    }
    
    @Override
    public Type visitIdentifierExpr(IdentifierExpr node) {
        // First check local scope
        Symbol symbol = currentScope.lookupVariable(node.getName());
        
        // Then check if we're in a class context (for field access)
        if (symbol == null && currentClass != null) {
            FieldDecl field = currentClass.getField(node.getName());
            if (field != null) {
                node.setResolvedType(field.getType());
                node.setLValue(true);
                return field.getType();
            }
        }
        
        if (symbol == null) {
            throw new SemanticError("Undefined variable '" + node.getName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        node.setResolvedType(symbol.getType());
        node.setLValue(true);
        return symbol.getType();
    }
    
    @Override
    public Type visitAssignExpr(AssignExpr node) {
        Type targetType = visit(node.getTarget());
        Type valueType = visit(node.getValue());
        
        if (!node.getTarget().isLValue()) {
            throw new SemanticError("Left side of assignment must be an l-value", 
                                   node.getLine(), node.getColumn());
        }
        
        // Type must match (with slicing allowed)
        if (!typesCompatible(targetType.asNonReference(), valueType.asNonReference(), node)) {
            throw new SemanticError("Type mismatch in assignment: cannot assign '" + valueType + 
                                   "' to '" + targetType + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        // Result of assignment is the value type
        node.setResolvedType(valueType.asNonReference());
        return valueType.asNonReference();
    }
    
    @Override
    public Type visitCallExpr(CallExpr node) {
        String name = node.getFunctionName();
        
        // Collect argument types
        List<Type> argTypes = new ArrayList<>();
        for (Expr arg : node.getArguments()) {
            argTypes.add(visit(arg));
        }
        
        // Check if this could be a constructor call
        ClassDecl cls = globalScope.lookupClass(name);
        if (cls != null) {
            // This is a constructor call
            return handleConstructorCall(node, cls, argTypes);
        }
        
        // Look up function
        List<FunctionDecl> candidates = globalScope.lookupFunctions(name);
        if (candidates.isEmpty()) {
            throw new SemanticError("Undefined function '" + name + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        // Find matching overload
        List<FunctionDecl> matches = findMatchingOverloads(candidates, argTypes, node);
        
        if (matches.isEmpty()) {
            throw new SemanticError("No matching function '" + name + "' for arguments", 
                                   node.getLine(), node.getColumn());
        }
        
        if (matches.size() > 1) {
            throw new SemanticError("Ambiguous call to function '" + name + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        FunctionDecl func = matches.get(0);
        node.setResolvedFunction(func);
        node.setResolvedType(func.getReturnType());
        
        // Check reference arguments are l-values
        for (int i = 0; i < func.getParameters().size(); i++) {
            Parameter param = func.getParameters().get(i);
            Expr arg = node.getArguments().get(i);
            if (param.isReference() && !arg.isLValue()) {
                throw new SemanticError("Argument for reference parameter must be an l-value", 
                                       arg.getLine(), arg.getColumn());
            }
        }
        
        return func.getReturnType();
    }
    
    private Type handleConstructorCall(CallExpr node, ClassDecl cls, List<Type> argTypes) {
        // Convert to ConstructorCallExpr would be ideal, but we'll handle it here
        // Find matching constructor
        List<ConstructorDecl> matches = new ArrayList<>();
        
        for (ConstructorDecl ctor : cls.getConstructors()) {
            if (matchesConstructorSignature(ctor, argTypes, node)) {
                matches.add(ctor);
            }
        }
        
        // If no user-defined constructors and no args, use default
        if (matches.isEmpty() && argTypes.isEmpty()) {
            if (cls.getConstructors().isEmpty() || cls.getDefaultConstructor() != null) {
                node.setResolvedType(cls.asType());
                return cls.asType();
            }
        }
        
        // Check for copy constructor pattern (single arg of same class type)
        if (matches.isEmpty() && argTypes.size() == 1) {
            Type argType = argTypes.get(0).asNonReference();
            if (argType.isClass() && argType.getClassName().equals(cls.getName())) {
                // Implicit copy construction
                node.setResolvedType(cls.asType());
                return cls.asType();
            }
            // Also check if it's a subclass (for slicing)
            if (argType.isClass()) {
                ClassDecl argClass = globalScope.lookupClass(argType.getClassName());
                if (argClass != null && argClass.isSubclassOf(cls)) {
                    node.setResolvedType(cls.asType());
                    return cls.asType();
                }
            }
        }
        
        if (matches.isEmpty()) {
            throw new SemanticError("No matching constructor for class '" + cls.getName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        if (matches.size() > 1) {
            throw new SemanticError("Ambiguous constructor call for class '" + cls.getName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        node.setResolvedType(cls.asType());
        return cls.asType();
    }
    
    private boolean matchesConstructorSignature(ConstructorDecl ctor, List<Type> argTypes, ASTNode node) {
        List<Parameter> params = ctor.getParameters();
        if (params.size() != argTypes.size()) {
            return false;
        }
        
        for (int i = 0; i < params.size(); i++) {
            Type paramType = params.get(i).getType().asNonReference();
            Type argType = argTypes.get(i).asNonReference();
            
            if (!paramType.sameBaseType(argType)) {
                return false;
            }
        }
        
        return true;
    }
    
    private List<FunctionDecl> findMatchingOverloads(List<FunctionDecl> candidates, 
                                                     List<Type> argTypes, 
                                                     ASTNode node) {
        List<FunctionDecl> exactMatches = new ArrayList<>();
        List<FunctionDecl> lvalueMatches = new ArrayList<>();
        
        for (FunctionDecl func : candidates) {
            List<Parameter> params = func.getParameters();
            if (params.size() != argTypes.size()) {
                continue;
            }
            
            boolean matches = true;
            boolean requiresLvalue = false;
            
            for (int i = 0; i < params.size(); i++) {
                Type paramType = params.get(i).getType();
                Type argType = argTypes.get(i);
                Expr arg = node instanceof CallExpr ? ((CallExpr)node).getArguments().get(i) : null;
                
                // Check base type match
                if (!paramType.asNonReference().sameBaseType(argType.asNonReference())) {
                    matches = false;
                    break;
                }
                
                // Check reference requirements
                if (params.get(i).isReference()) {
                    requiresLvalue = true;
                    if (arg != null && !arg.isLValue()) {
                        matches = false;
                        break;
                    }
                }
            }
            
            if (matches) {
                if (requiresLvalue) {
                    lvalueMatches.add(func);
                } else {
                    exactMatches.add(func);
                }
            }
        }
        
        // Prefer non-reference overloads when argument is r-value
        // But if all args are l-values and both match, it's ambiguous
        if (!exactMatches.isEmpty()) {
            // Check if there's also an lvalue match - might be ambiguous
            if (!lvalueMatches.isEmpty()) {
                // Check if args are all lvalues - if so, ambiguous
                boolean allLvalues = true;
                if (node instanceof CallExpr) {
                    for (Expr arg : ((CallExpr)node).getArguments()) {
                        if (!arg.isLValue()) {
                            allLvalues = false;
                            break;
                        }
                    }
                }
                if (allLvalues) {
                    // Both match - ambiguous
                    List<FunctionDecl> all = new ArrayList<>();
                    all.addAll(exactMatches);
                    all.addAll(lvalueMatches);
                    return all;
                }
            }
            return exactMatches;
        }
        
        return lvalueMatches;
    }
    
    @Override
    public Type visitMemberAccessExpr(MemberAccessExpr node) {
        Type objectType = visit(node.getObject());
        objectType = objectType.asNonReference();
        
        if (!objectType.isClass()) {
            throw new SemanticError("Member access requires class type", 
                                   node.getLine(), node.getColumn());
        }
        
        ClassDecl cls = globalScope.lookupClass(objectType.getClassName());
        if (cls == null) {
            throw new SemanticError("Unknown class type '" + objectType.getClassName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        FieldDecl field = cls.getField(node.getMemberName());
        if (field == null) {
            throw new SemanticError("Unknown field '" + node.getMemberName() + 
                                   "' in class '" + cls.getName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        node.setResolvedField(field);
        node.setResolvedType(field.getType());
        node.setLValue(true);
        return field.getType();
    }
    
    @Override
    public Type visitMethodCallExpr(MethodCallExpr node) {
        Type objectType = visit(node.getObject());
        Type staticType = objectType.asNonReference();
        
        if (!staticType.isClass()) {
            throw new SemanticError("Method call requires class type", 
                                   node.getLine(), node.getColumn());
        }
        
        ClassDecl cls = globalScope.lookupClass(staticType.getClassName());
        if (cls == null) {
            throw new SemanticError("Unknown class type '" + staticType.getClassName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        // Collect argument types
        List<Type> argTypes = new ArrayList<>();
        for (Expr arg : node.getArguments()) {
            argTypes.add(visit(arg));
        }
        
        // Find matching method
        List<MethodDecl> candidates = cls.findMethodsByName(node.getMethodName());
        if (candidates.isEmpty()) {
            throw new SemanticError("Unknown method '" + node.getMethodName() + 
                                   "' in class '" + cls.getName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        List<MethodDecl> matches = findMatchingMethodOverloads(candidates, argTypes, node);
        
        if (matches.isEmpty()) {
            throw new SemanticError("No matching method '" + node.getMethodName() + 
                                   "' for arguments", 
                                   node.getLine(), node.getColumn());
        }
        
        if (matches.size() > 1) {
            throw new SemanticError("Ambiguous method call '" + node.getMethodName() + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        MethodDecl method = matches.get(0);
        node.setResolvedMethod(method);
        node.setResolvedType(method.getReturnType());
        
        // Determine if dynamic dispatch should be used
        // Dynamic dispatch is used when:
        // 1. The object is a reference type
        // 2. The method is virtual in the static type's hierarchy
        boolean isReference = objectType.isReference();
        boolean isVirtual = cls.isMethodVirtual(method.getSignature());
        node.setUseDynamicDispatch(isReference && isVirtual);
        
        // Check reference arguments are l-values
        for (int i = 0; i < method.getParameters().size(); i++) {
            Parameter param = method.getParameters().get(i);
            Expr arg = node.getArguments().get(i);
            if (param.isReference() && !arg.isLValue()) {
                throw new SemanticError("Argument for reference parameter must be an l-value", 
                                       arg.getLine(), arg.getColumn());
            }
        }
        
        return method.getReturnType();
    }
    
    private List<MethodDecl> findMatchingMethodOverloads(List<MethodDecl> candidates, 
                                                         List<Type> argTypes,
                                                         MethodCallExpr node) {
        List<MethodDecl> matches = new ArrayList<>();
        
        for (MethodDecl method : candidates) {
            List<Parameter> params = method.getParameters();
            if (params.size() != argTypes.size()) {
                continue;
            }
            
            boolean matches_ = true;
            for (int i = 0; i < params.size(); i++) {
                Type paramType = params.get(i).getType().asNonReference();
                Type argType = argTypes.get(i).asNonReference();
                
                if (!paramType.sameBaseType(argType)) {
                    matches_ = false;
                    break;
                }
                
                // Check reference requirements
                if (params.get(i).isReference()) {
                    Expr arg = node.getArguments().get(i);
                    if (!arg.isLValue()) {
                        matches_ = false;
                        break;
                    }
                }
            }
            
            if (matches_) {
                matches.add(method);
            }
        }
        
        return matches;
    }
    
    @Override
    public Type visitConstructorCallExpr(ConstructorCallExpr node) {
        String className = node.getClassName();
        ClassDecl cls = globalScope.lookupClass(className);
        
        if (cls == null) {
            throw new SemanticError("Unknown class '" + className + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        node.setResolvedClass(cls);
        
        // Collect argument types
        List<Type> argTypes = new ArrayList<>();
        for (Expr arg : node.getArguments()) {
            argTypes.add(visit(arg));
        }
        
        // Find matching constructor
        List<ConstructorDecl> matches = new ArrayList<>();
        for (ConstructorDecl ctor : cls.getConstructors()) {
            if (matchesConstructorSignature(ctor, argTypes, node)) {
                matches.add(ctor);
            }
        }
        
        // Check for default constructor
        if (matches.isEmpty() && argTypes.isEmpty()) {
            if (cls.getConstructors().isEmpty() || cls.getDefaultConstructor() != null) {
                node.setResolvedType(cls.asType());
                return cls.asType();
            }
        }
        
        // Check for copy constructor
        if (matches.isEmpty() && argTypes.size() == 1) {
            Type argType = argTypes.get(0).asNonReference();
            if (argType.isClass()) {
                ClassDecl argClass = globalScope.lookupClass(argType.getClassName());
                if (argClass != null && argClass.isSubclassOf(cls)) {
                    node.setResolvedType(cls.asType());
                    return cls.asType();
                }
            }
        }
        
        if (matches.isEmpty()) {
            throw new SemanticError("No matching constructor for class '" + className + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        if (matches.size() > 1) {
            throw new SemanticError("Ambiguous constructor call for class '" + className + "'", 
                                   node.getLine(), node.getColumn());
        }
        
        node.setResolvedConstructor(matches.get(0));
        node.setResolvedType(cls.asType());
        return cls.asType();
    }
}
