package de.hsbi.cpp.interpreter;

import de.hsbi.cpp.ast.*;
import de.hsbi.cpp.ast.decl.*;
import de.hsbi.cpp.ast.stmt.*;
import de.hsbi.cpp.ast.expr.*;
import de.hsbi.cpp.runtime.*;
import de.hsbi.cpp.semantic.Scope;

import java.io.PrintStream;
import java.util.*;

public class Interpreter implements ASTVisitor<RuntimeValue> {
    private final Scope globalScope;
    private Environment globalEnv;
    private Environment currentEnv;
    private RuntimeValue currentObject; // 'this' equivalent for method calls
    private PrintStream out;
    
    public Interpreter(Scope globalScope) {
        this.globalScope = globalScope;
        this.globalEnv = new Environment(null, "global");
        this.currentEnv = globalEnv;
        this.out = System.out;
    }
    
    public void setOutput(PrintStream out) {
        this.out = out;
    }
    
    public Environment getGlobalEnvironment() {
        return globalEnv;
    }
    
    public void setCurrentEnvironment(Environment env) {
        this.currentEnv = env;
    }
    
    public Environment getCurrentEnvironment() {
        return currentEnv;
    }
    
    private RuntimeValue visit(ASTNode node) {
        return node.accept(this);
    }
    
    public RuntimeValue interpret(Program program) {
        // Execute main function if present
        FunctionDecl main = program.getMainFunction();
        if (main != null) {
            return executeFunction(main, new ArrayList<>(), new ArrayList<>());
        }
        return RuntimeValue.defaultVoid();
    }
    
    public RuntimeValue executeInSession(Stmt stmt, Environment sessionEnv) {
        Environment saved = currentEnv;
        currentEnv = sessionEnv;
        try {
            return visit(stmt);
        } finally {
            currentEnv = saved;
        }
    }
    
    @Override
    public RuntimeValue visitProgram(Program node) {
        return interpret(node);
    }
    
    @Override
    public RuntimeValue visitClassDecl(ClassDecl node) {
        // Classes are handled during semantic analysis
        return null;
    }
    
    @Override
    public RuntimeValue visitFunctionDecl(FunctionDecl node) {
        // Functions are called, not visited directly
        return null;
    }
    
    @Override
    public RuntimeValue visitMethodDecl(MethodDecl node) {
        // Methods are called, not visited directly
        return null;
    }
    
    @Override
    public RuntimeValue visitConstructorDecl(ConstructorDecl node) {
        // Constructors are called, not visited directly
        return null;
    }
    
    @Override
    public RuntimeValue visitFieldDecl(FieldDecl node) {
        // Fields are initialized in object creation
        return null;
    }
    
    @Override
    public RuntimeValue visitParameter(Parameter node) {
        return null;
    }
    
    @Override
    public RuntimeValue visitBlockStmt(BlockStmt node) {
        Environment blockEnv = new Environment(currentEnv, "block");
        Environment saved = currentEnv;
        currentEnv = blockEnv;
        
        RuntimeValue result = RuntimeValue.defaultVoid();
        try {
            for (Stmt stmt : node.getStatements()) {
                result = visit(stmt);
            }
        } finally {
            currentEnv = saved;
        }
        
        return result;
    }
    
    @Override
    public RuntimeValue visitVarDeclStmt(VarDeclStmt node) {
        Type type = node.getType().asNonReference();
        RuntimeValue value;
        
        if (node.hasInitializer()) {
            value = visit(node.getInitializer());
            
            if (node.isReference()) {
                // Reference: store reference to the original value
                RuntimeValue target = getVariableReference(node.getInitializer());
                currentEnv.defineReference(node.getName(), target);
                return RuntimeValue.defaultVoid();
            } else {
                // Value: copy the value
                if (type.isClass() && value.isClass()) {
                    ClassDecl targetClass = globalScope.lookupClass(type.getClassName());
                    ClassDecl sourceClass = value.getDynamicClass();
                    
                    // Check for slicing
                    if (sourceClass != null && !sourceClass.getName().equals(type.getClassName())) {
                        value = value.sliceTo(type, targetClass);
                    } else {
                        value = value.copy();
                        value.setDynamicClass(targetClass);
                    }
                } else {
                    value = value.copy();
                }
            }
        } else {
            // No initializer - use default value
            if (type.isClass()) {
                value = createDefaultObject(globalScope.lookupClass(type.getClassName()));
            } else {
                value = RuntimeValue.forType(type);
            }
        }
        
        currentEnv.define(node.getName(), value);
        return RuntimeValue.defaultVoid();
    }
    
    private RuntimeValue getVariableReference(Expr expr) {
        if (expr instanceof IdentifierExpr) {
            String name = ((IdentifierExpr) expr).getName();
            RuntimeValue val = currentEnv.get(name);
            if (val == null && currentObject != null) {
                // Try field access
                val = currentObject.getField(name);
            }
            return val;
        } else if (expr instanceof MemberAccessExpr) {
            MemberAccessExpr mac = (MemberAccessExpr) expr;
            RuntimeValue obj = visit(mac.getObject());
            return obj.getField(mac.getMemberName());
        }
        throw new RuntimeError("Cannot get reference to expression", expr.getLine(), expr.getColumn());
    }
    
    @Override
    public RuntimeValue visitIfStmt(IfStmt node) {
        RuntimeValue condition = visit(node.getCondition());
        
        if (isTruthy(condition)) {
            return visit(node.getThenBranch());
        } else if (node.hasElseBranch()) {
            return visit(node.getElseBranch());
        }
        
        return RuntimeValue.defaultVoid();
    }
    
    @Override
    public RuntimeValue visitWhileStmt(WhileStmt node) {
        while (isTruthy(visit(node.getCondition()))) {
            visit(node.getBody());
        }
        return RuntimeValue.defaultVoid();
    }
    
    private boolean isTruthy(RuntimeValue value) {
        Type type = value.getType().asNonReference();
        switch (type.getKind()) {
            case BOOL:
                return value.getBool();
            case INT:
                return value.getInt() != 0;
            case CHAR:
                return value.getChar() != '\0';
            case STRING:
                return !value.getString().isEmpty();
            default:
                return true;
        }
    }
    
    @Override
    public RuntimeValue visitReturnStmt(ReturnStmt node) {
        RuntimeValue value = RuntimeValue.defaultVoid();
        if (node.hasValue()) {
            value = visit(node.getValue()).copy();
        }
        throw new ReturnException(value);
    }
    
    @Override
    public RuntimeValue visitExprStmt(ExprStmt node) {
        return visit(node.getExpression());
    }
    
    @Override
    public RuntimeValue visitBinaryExpr(BinaryExpr node) {
        BinaryExpr.Operator op = node.getOperator();
        
        // Short-circuit evaluation for && and ||
        if (op == BinaryExpr.Operator.AND) {
            RuntimeValue left = visit(node.getLeft());
            if (!isTruthy(left)) {
                return new RuntimeValue(Type.boolType(), false);
            }
            RuntimeValue right = visit(node.getRight());
            return new RuntimeValue(Type.boolType(), isTruthy(right));
        }
        
        if (op == BinaryExpr.Operator.OR) {
            RuntimeValue left = visit(node.getLeft());
            if (isTruthy(left)) {
                return new RuntimeValue(Type.boolType(), true);
            }
            RuntimeValue right = visit(node.getRight());
            return new RuntimeValue(Type.boolType(), isTruthy(right));
        }
        
        RuntimeValue left = visit(node.getLeft());
        RuntimeValue right = visit(node.getRight());
        
        // Arithmetic operations
        if (node.isArithmetic()) {
            int l = left.getInt();
            int r = right.getInt();
            int result;
            
            switch (op) {
                case ADD: result = l + r; break;
                case SUB: result = l - r; break;
                case MUL: result = l * r; break;
                case DIV:
                    if (r == 0) {
                        throw new RuntimeError("Division by zero", node.getLine(), node.getColumn());
                    }
                    result = l / r;
                    break;
                case MOD:
                    if (r == 0) {
                        throw new RuntimeError("Modulo by zero", node.getLine(), node.getColumn());
                    }
                    result = l % r;
                    break;
                default:
                    throw new RuntimeError("Unknown arithmetic operator", node.getLine(), node.getColumn());
            }
            
            return new RuntimeValue(Type.intType(), result);
        }
        
        // Comparison operations (int and char)
        if (node.isComparison()) {
            int l, r;
            if (left.getType().asNonReference().getKind() == Type.Kind.CHAR) {
                l = left.getChar();
                r = right.getChar();
            } else {
                l = left.getInt();
                r = right.getInt();
            }
            
            boolean result;
            switch (op) {
                case LT: result = l < r; break;
                case LE: result = l <= r; break;
                case GT: result = l > r; break;
                case GE: result = l >= r; break;
                default:
                    throw new RuntimeError("Unknown comparison operator", node.getLine(), node.getColumn());
            }
            
            return new RuntimeValue(Type.boolType(), result);
        }
        
        // Equality operations
        if (node.isEquality()) {
            boolean result;
            Type leftType = left.getType().asNonReference();
            
            switch (leftType.getKind()) {
                case INT:
                    result = left.getInt() == right.getInt();
                    break;
                case BOOL:
                    result = left.getBool() == right.getBool();
                    break;
                case CHAR:
                    result = left.getChar() == right.getChar();
                    break;
                case STRING:
                    result = left.getString().equals(right.getString());
                    break;
                default:
                    throw new RuntimeError("Cannot compare this type", node.getLine(), node.getColumn());
            }
            
            if (op == BinaryExpr.Operator.NE) {
                result = !result;
            }
            
            return new RuntimeValue(Type.boolType(), result);
        }
        
        throw new RuntimeError("Unknown binary operator", node.getLine(), node.getColumn());
    }
    
    @Override
    public RuntimeValue visitUnaryExpr(UnaryExpr node) {
        RuntimeValue operand = visit(node.getOperand());
        UnaryExpr.Operator op = node.getOperator();
        
        switch (op) {
            case PLUS:
                return new RuntimeValue(Type.intType(), operand.getInt());
            case MINUS:
                return new RuntimeValue(Type.intType(), -operand.getInt());
            case NOT:
                return new RuntimeValue(Type.boolType(), !operand.getBool());
            default:
                throw new RuntimeError("Unknown unary operator", node.getLine(), node.getColumn());
        }
    }
    
    @Override
    public RuntimeValue visitLiteralExpr(LiteralExpr node) {
        switch (node.getKind()) {
            case INT:
                return new RuntimeValue(Type.intType(), node.getIntValue());
            case BOOL:
                return new RuntimeValue(Type.boolType(), node.getBoolValue());
            case CHAR:
                return new RuntimeValue(Type.charType(), node.getCharValue());
            case STRING:
                return new RuntimeValue(Type.stringType(), node.getStringValue());
            default:
                throw new RuntimeError("Unknown literal type", node.getLine(), node.getColumn());
        }
    }
    
    @Override
    public RuntimeValue visitIdentifierExpr(IdentifierExpr node) {
        String name = node.getName();
        
        // First check local environment
        RuntimeValue value = currentEnv.get(name);
        if (value != null) {
            return value;
        }
        
        // Then check if we're in an object context (method call)
        if (currentObject != null) {
            RuntimeValue field = currentObject.getField(name);
            if (field != null) {
                return field;
            }
        }
        
        throw new RuntimeError("Undefined variable '" + name + "'", node.getLine(), node.getColumn());
    }
    
    @Override
    public RuntimeValue visitAssignExpr(AssignExpr node) {
        RuntimeValue value = visit(node.getValue());
        Expr target = node.getTarget();
        
        if (target instanceof IdentifierExpr) {
            String name = ((IdentifierExpr) target).getName();
            
            // Check if it's a field in current object
            if (currentObject != null && currentObject.getField(name) != null) {
                RuntimeValue field = currentObject.getField(name);
                assignValue(field, value, target);
                return value.copy();
            }
            
            // Otherwise it's a local variable
            RuntimeValue existing = currentEnv.get(name);
            if (existing != null) {
                assignValue(existing, value, target);
                return value.copy();
            }
            
            throw new RuntimeError("Undefined variable '" + name + "'", target.getLine(), target.getColumn());
            
        } else if (target instanceof MemberAccessExpr) {
            MemberAccessExpr mac = (MemberAccessExpr) target;
            RuntimeValue obj = visit(mac.getObject());
            RuntimeValue field = obj.getField(mac.getMemberName());
            assignValue(field, value, target);
            return value.copy();
        }
        
        throw new RuntimeError("Invalid assignment target", target.getLine(), target.getColumn());
    }
    
    private void assignValue(RuntimeValue target, RuntimeValue source, ASTNode node) {
        Type targetType = target.getType().asNonReference();
        Type sourceType = source.getType().asNonReference();
        
        if (targetType.isClass() && sourceType.isClass()) {
            ClassDecl targetClass = globalScope.lookupClass(targetType.getClassName());
            ClassDecl sourceClass = source.getDynamicClass();
            
            // Handle slicing
            if (sourceClass != null && !targetClass.getName().equals(sourceClass.getName())) {
                target.copyFieldsFrom(source, targetClass);
            } else {
                target.copyFieldsFrom(source, targetClass);
            }
        } else {
            target.setValue(source.getValue());
            if (source.getDynamicClass() != null) {
                target.setDynamicClass(source.getDynamicClass());
            }
        }
    }
    
    @Override
    public RuntimeValue visitCallExpr(CallExpr node) {
        String name = node.getFunctionName();
        
        // Check for built-in functions
        if (isBuiltinFunction(name)) {
            return executeBuiltin(name, node);
        }
        
        // Check if it's a constructor call
        ClassDecl cls = globalScope.lookupClass(name);
        if (cls != null) {
            return createObject(cls, node.getArguments(), node);
        }
        
        // Regular function call
        FunctionDecl func = node.getResolvedFunction();
        if (func == null) {
            throw new RuntimeError("Undefined function '" + name + "'", node.getLine(), node.getColumn());
        }
        
        return executeFunction(func, func.getParameters(), node.getArguments());
    }
    
    private boolean isBuiltinFunction(String name) {
        return name.equals("print_int") || name.equals("print_bool") ||
               name.equals("print_char") || name.equals("print_string");
    }
    
    private RuntimeValue executeBuiltin(String name, CallExpr node) {
        if (node.getArguments().size() != 1) {
            throw new RuntimeError("Built-in function '" + name + "' expects 1 argument", 
                                  node.getLine(), node.getColumn());
        }
        
        RuntimeValue arg = visit(node.getArguments().get(0));
        
        switch (name) {
            case "print_int":
                out.println(arg.getInt());
                break;
            case "print_bool":
                out.println(arg.getBool() ? 1 : 0);
                break;
            case "print_char":
                out.println(arg.getChar());
                break;
            case "print_string":
                out.println(arg.getString());
                break;
        }
        
        return RuntimeValue.defaultVoid();
    }
    
    private RuntimeValue executeFunction(FunctionDecl func, List<Parameter> params, List<Expr> args) {
        Environment funcEnv = new Environment(globalEnv, "function:" + func.getName());
        
        // Bind arguments to parameters
        for (int i = 0; i < params.size(); i++) {
            Parameter param = params.get(i);
            RuntimeValue argValue = visit(args.get(i));
            
            if (param.isReference()) {
                // Pass by reference
                RuntimeValue target = getVariableReference(args.get(i));
                funcEnv.defineReference(param.getName(), target);
            } else {
                // Pass by value (copy)
                funcEnv.define(param.getName(), argValue.copy());
            }
        }
        
        Environment saved = currentEnv;
        currentEnv = funcEnv;
        
        try {
            if (func.getBody() != null) {
                for (Stmt stmt : func.getBody().getStatements()) {
                    visit(stmt);
                }
            }
            return RuntimeValue.defaultVoid();
        } catch (ReturnException e) {
            return e.getValue();
        } finally {
            currentEnv = saved;
        }
    }
    
    @Override
    public RuntimeValue visitMemberAccessExpr(MemberAccessExpr node) {
        RuntimeValue obj = visit(node.getObject());
        String memberName = node.getMemberName();
        
        RuntimeValue field = obj.getField(memberName);
        if (field == null) {
            throw new RuntimeError("Unknown field '" + memberName + "'", 
                                  node.getLine(), node.getColumn());
        }
        
        return field;
    }
    
    @Override
    public RuntimeValue visitMethodCallExpr(MethodCallExpr node) {
        RuntimeValue obj = visit(node.getObject());
        String methodName = node.getMethodName();
        
        // Determine which class to use for method lookup
        ClassDecl cls;
        if (node.useDynamicDispatch() && obj.getDynamicClass() != null) {
            // Dynamic dispatch - use dynamic type
            cls = obj.getDynamicClass();
        } else {
            // Static dispatch - use static type
            Type staticType = node.getObject().getResolvedType().asNonReference();
            cls = globalScope.lookupClass(staticType.getClassName());
        }
        
        // Find the method
        MethodDecl method = findMethod(cls, methodName, node.getArguments().size());
        if (method == null) {
            throw new RuntimeError("Unknown method '" + methodName + "'", 
                                  node.getLine(), node.getColumn());
        }
        
        return executeMethod(method, obj, node.getArguments(), node);
    }
    
    private MethodDecl findMethod(ClassDecl cls, String name, int argCount) {
        for (MethodDecl m : cls.getAllMethods().values()) {
            if (m.getName().equals(name) && m.getParameters().size() == argCount) {
                return m;
            }
        }
        return null;
    }
    
    private RuntimeValue executeMethod(MethodDecl method, RuntimeValue obj, 
                                       List<Expr> args, ASTNode node) {
        Environment methodEnv = new Environment(globalEnv, "method:" + method.getName());
        
        // Bind arguments to parameters
        List<Parameter> params = method.getParameters();
        for (int i = 0; i < params.size(); i++) {
            Parameter param = params.get(i);
            RuntimeValue argValue = visit(args.get(i));
            
            if (param.isReference()) {
                RuntimeValue target = getVariableReference(args.get(i));
                methodEnv.defineReference(param.getName(), target);
            } else {
                methodEnv.define(param.getName(), argValue.copy());
            }
        }
        
        Environment savedEnv = currentEnv;
        RuntimeValue savedObj = currentObject;
        currentEnv = methodEnv;
        currentObject = obj;
        
        try {
            if (method.getBody() != null) {
                for (Stmt stmt : method.getBody().getStatements()) {
                    visit(stmt);
                }
            }
            return RuntimeValue.defaultVoid();
        } catch (ReturnException e) {
            return e.getValue();
        } finally {
            currentEnv = savedEnv;
            currentObject = savedObj;
        }
    }
    
    @Override
    public RuntimeValue visitConstructorCallExpr(ConstructorCallExpr node) {
        ClassDecl cls = node.getResolvedClass();
        if (cls == null) {
            cls = globalScope.lookupClass(node.getClassName());
        }
        
        return createObject(cls, node.getArguments(), node);
    }
    
    private RuntimeValue createObject(ClassDecl cls, List<Expr> args, ASTNode node) {
        // Create object with all fields initialized to defaults
        RuntimeValue obj = createDefaultObject(cls);
        
        // Run base class constructors first
        runBaseConstructors(cls, obj);
        
        // Find and run the appropriate constructor
        ConstructorDecl ctor = findConstructor(cls, args, node);
        if (ctor != null) {
            executeConstructor(ctor, obj, args, node);
        } else if (!args.isEmpty()) {
            // Check for copy construction
            if (args.size() == 1) {
                RuntimeValue arg = visit(args.get(0));
                if (arg.isClass()) {
                    // Copy construction
                    ClassDecl argClass = arg.getDynamicClass();
                    if (argClass != null && argClass.isSubclassOf(cls)) {
                        obj.copyFieldsFrom(arg, cls);
                        return obj;
                    }
                }
            }
            throw new RuntimeError("No matching constructor found", node.getLine(), node.getColumn());
        }
        
        return obj;
    }
    
    private RuntimeValue createDefaultObject(ClassDecl cls) {
        Map<String, RuntimeValue> fields = new LinkedHashMap<>();
        
        // Initialize all fields (including inherited) to defaults
        for (Map.Entry<String, FieldDecl> entry : cls.getAllFields().entrySet()) {
            String fieldName = entry.getKey();
            FieldDecl field = entry.getValue();
            Type fieldType = field.getType();
            
            RuntimeValue value;
            if (fieldType.isClass()) {
                ClassDecl fieldClass = globalScope.lookupClass(fieldType.getClassName());
                value = createDefaultObject(fieldClass);
            } else {
                value = RuntimeValue.forType(fieldType);
            }
            
            fields.put(fieldName, value);
        }
        
        return new RuntimeValue(cls.asType(), fields, cls);
    }
    
    private void runBaseConstructors(ClassDecl cls, RuntimeValue obj) {
        if (cls.getBaseClass() != null) {
            // Recursively run base class constructors
            runBaseConstructors(cls.getBaseClass(), obj);
            
            // Run the base class's default constructor
            ConstructorDecl baseCtor = cls.getBaseClass().getDefaultConstructor();
            if (baseCtor != null) {
                executeConstructor(baseCtor, obj, new ArrayList<>(), null);
            }
        }
    }
    
    private ConstructorDecl findConstructor(ClassDecl cls, List<Expr> args, ASTNode node) {
        List<Type> argTypes = new ArrayList<>();
        for (Expr arg : args) {
            argTypes.add(arg.getResolvedType());
        }
        
        for (ConstructorDecl ctor : cls.getConstructors()) {
            if (matchesParameters(ctor.getParameters(), argTypes)) {
                return ctor;
            }
        }
        
        // If no args and no explicit default constructor, it's OK (use field defaults)
        if (args.isEmpty()) {
            return cls.getDefaultConstructor(); // May be null
        }
        
        return null;
    }
    
    private boolean matchesParameters(List<Parameter> params, List<Type> argTypes) {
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
    
    private void executeConstructor(ConstructorDecl ctor, RuntimeValue obj, 
                                    List<Expr> args, ASTNode node) {
        Environment ctorEnv = new Environment(globalEnv, "constructor:" + ctor.getName());
        
        // Bind arguments to parameters
        List<Parameter> params = ctor.getParameters();
        for (int i = 0; i < params.size(); i++) {
            Parameter param = params.get(i);
            RuntimeValue argValue = visit(args.get(i));
            
            if (param.isReference()) {
                RuntimeValue target = getVariableReference(args.get(i));
                ctorEnv.defineReference(param.getName(), target);
            } else {
                ctorEnv.define(param.getName(), argValue.copy());
            }
        }
        
        Environment savedEnv = currentEnv;
        RuntimeValue savedObj = currentObject;
        currentEnv = ctorEnv;
        currentObject = obj;
        
        try {
            if (ctor.getBody() != null) {
                for (Stmt stmt : ctor.getBody().getStatements()) {
                    visit(stmt);
                }
            }
        } catch (ReturnException e) {
            // Constructors can have early returns (without value)
        } finally {
            currentEnv = savedEnv;
            currentObject = savedObj;
        }
    }
}
