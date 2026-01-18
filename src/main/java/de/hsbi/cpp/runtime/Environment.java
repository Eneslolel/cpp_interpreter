package de.hsbi.cpp.runtime;

import java.util.*;

public class Environment {
    private final Environment parent;
    private final Map<String, RuntimeValue> variables;
    private final Map<String, RuntimeValue> references; // Maps ref names to their targets
    private final String name;
    
    public Environment(Environment parent, String name) {
        this.parent = parent;
        this.variables = new LinkedHashMap<>();
        this.references = new LinkedHashMap<>();
        this.name = name;
    }
    
    public Environment getParent() { return parent; }
    public String getName() { return name; }
    
    /**
     * Define a new variable in this environment
     */
    public void define(String name, RuntimeValue value) {
        variables.put(name, value);
    }
    
    /**
     * Define a reference variable that points to another variable's value
     */
    public void defineReference(String name, RuntimeValue target) {
        references.put(name, target);
    }
    
    /**
     * Get a variable's value (following references)
     */
    public RuntimeValue get(String name) {
        // First check references in this scope
        if (references.containsKey(name)) {
            return references.get(name);
        }
        
        // Then check variables in this scope
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        
        // Then check parent
        if (parent != null) {
            return parent.get(name);
        }
        
        return null;
    }
    
    /**
     * Check if this is a reference variable
     */
    public boolean isReference(String name) {
        if (references.containsKey(name)) {
            return true;
        }
        if (variables.containsKey(name)) {
            return false;
        }
        if (parent != null) {
            return parent.isReference(name);
        }
        return false;
    }
    
    /**
     * Set a variable's value (following references)
     */
    public void set(String name, RuntimeValue value) {
        // First check references in this scope
        if (references.containsKey(name)) {
            // Get the target and update it
            RuntimeValue target = references.get(name);
            target.setValue(value.getValue());
            if (value.getDynamicClass() != null) {
                target.setDynamicClass(value.getDynamicClass());
            }
            return;
        }
        
        // Then check variables in this scope
        if (variables.containsKey(name)) {
            RuntimeValue existing = variables.get(name);
            existing.setValue(value.getValue());
            if (value.getDynamicClass() != null) {
                existing.setDynamicClass(value.getDynamicClass());
            }
            return;
        }
        
        // Then check parent
        if (parent != null) {
            parent.set(name, value);
            return;
        }
        
        // If not found, define it locally (for REPL)
        variables.put(name, value);
    }
    
    /**
     * Check if a variable exists
     */
    public boolean exists(String name) {
        if (variables.containsKey(name) || references.containsKey(name)) {
            return true;
        }
        if (parent != null) {
            return parent.exists(name);
        }
        return false;
    }
    
    /**
     * Check if a variable exists locally
     */
    public boolean existsLocally(String name) {
        return variables.containsKey(name) || references.containsKey(name);
    }
    
    /**
     * Get all local variable names (for debugging)
     */
    public Set<String> getLocalNames() {
        Set<String> names = new HashSet<>();
        names.addAll(variables.keySet());
        names.addAll(references.keySet());
        return names;
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Environment[").append(name).append("]: ");
        sb.append("vars=").append(variables.keySet());
        sb.append(", refs=").append(references.keySet());
        return sb.toString();
    }
}
