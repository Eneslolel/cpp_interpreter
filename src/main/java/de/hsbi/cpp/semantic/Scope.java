package de.hsbi.cpp.semantic;

import de.hsbi.cpp.ast.Type;
import de.hsbi.cpp.ast.decl.*;

import java.util.*;

public class Scope {
    private final Scope parent;
    private final Map<String, Symbol> symbols;
    private final Map<String, List<FunctionDecl>> functions; // name -> overloads
    private final Map<String, ClassDecl> classes;
    private final String name; // for debugging
    
    public Scope(Scope parent, String name) {
        this.parent = parent;
        this.symbols = new LinkedHashMap<>();
        this.functions = new LinkedHashMap<>();
        this.classes = new LinkedHashMap<>();
        this.name = name;
    }
    
    public Scope getParent() { return parent; }
    public String getName() { return name; }
    
    // Variable handling
    public boolean defineVariable(String name, Type type, boolean isReference, Object declaration) {
        if (symbols.containsKey(name)) {
            return false; // Already defined in this scope
        }
        symbols.put(name, new Symbol(name, Symbol.Kind.VARIABLE, type, isReference, declaration));
        return true;
    }
    
    public Symbol lookupVariable(String name) {
        Symbol symbol = symbols.get(name);
        if (symbol != null && symbol.getKind() == Symbol.Kind.VARIABLE) {
            return symbol;
        }
        if (parent != null) {
            return parent.lookupVariable(name);
        }
        return null;
    }
    
    public Symbol lookupVariableLocal(String name) {
        Symbol symbol = symbols.get(name);
        if (symbol != null && symbol.getKind() == Symbol.Kind.VARIABLE) {
            return symbol;
        }
        return null;
    }
    
    // Function handling
    public boolean defineFunction(FunctionDecl func) {
        String name = func.getName();
        List<FunctionDecl> overloads = functions.computeIfAbsent(name, k -> new ArrayList<>());
        
        // Check for duplicate signature
        for (FunctionDecl existing : overloads) {
            if (existing.getSignature().equals(func.getSignature())) {
                return false; // Duplicate definition
            }
        }
        
        overloads.add(func);
        return true;
    }
    
    public List<FunctionDecl> lookupFunctions(String name) {
        List<FunctionDecl> result = new ArrayList<>();
        List<FunctionDecl> local = functions.get(name);
        if (local != null) {
            result.addAll(local);
        }
        if (parent != null) {
            result.addAll(parent.lookupFunctions(name));
        }
        return result;
    }
    
    public FunctionDecl lookupFunction(String name, List<Type> argTypes) {
        List<FunctionDecl> candidates = lookupFunctions(name);
        List<FunctionDecl> matches = new ArrayList<>();
        
        for (FunctionDecl func : candidates) {
            if (matchesSignature(func, argTypes)) {
                matches.add(func);
            }
        }
        
        if (matches.size() == 1) {
            return matches.get(0);
        }
        return null; // No match or ambiguous
    }
    
    private boolean matchesSignature(FunctionDecl func, List<Type> argTypes) {
        List<Parameter> params = func.getParameters();
        if (params.size() != argTypes.size()) {
            return false;
        }
        
        for (int i = 0; i < params.size(); i++) {
            Type paramType = params.get(i).getType();
            Type argType = argTypes.get(i);
            
            // Check if types match (ignoring reference for argument types)
            if (!paramType.sameBaseType(argType.asNonReference())) {
                return false;
            }
        }
        
        return true;
    }
    
    // Class handling
    public boolean defineClass(ClassDecl cls) {
        if (classes.containsKey(cls.getName())) {
            return false;
        }
        classes.put(cls.getName(), cls);
        return true;
    }
    
    public ClassDecl lookupClass(String name) {
        ClassDecl cls = classes.get(name);
        if (cls != null) {
            return cls;
        }
        if (parent != null) {
            return parent.lookupClass(name);
        }
        return null;
    }
    
    // Check if a name is defined locally (for redeclaration check)
    public boolean isDefinedLocally(String name) {
        return symbols.containsKey(name);
    }
    
    // Get all variables in this scope (for debugging)
    public Collection<Symbol> getAllSymbols() {
        return symbols.values();
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Scope[").append(name).append("]: ");
        sb.append("vars=").append(symbols.keySet());
        sb.append(", funcs=").append(functions.keySet());
        sb.append(", classes=").append(classes.keySet());
        return sb.toString();
    }
}
