package de.hsbi.cpp.ast.decl;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.Type;

import java.util.*;

public class ClassDecl extends Decl {
    private final String baseName; // null if no base class
    private final List<FieldDecl> fields;
    private final List<ConstructorDecl> constructors;
    private final List<MethodDecl> methods;
    
    // Resolved during semantic analysis
    private ClassDecl baseClass;
    private Map<String, FieldDecl> allFields; // including inherited
    private Map<String, MethodDecl> allMethods; // including inherited (key = signature)
    private Map<String, Boolean> virtualTable; // method signature -> is virtual in this class's hierarchy
    
    public ClassDecl(String name, String baseName, List<FieldDecl> fields, 
                     List<ConstructorDecl> constructors, List<MethodDecl> methods,
                     int line, int column) {
        super(name, line, column);
        this.baseName = baseName;
        this.fields = fields != null ? fields : new ArrayList<>();
        this.constructors = constructors != null ? constructors : new ArrayList<>();
        this.methods = methods != null ? methods : new ArrayList<>();
    }
    
    public String getBaseName() { return baseName; }
    public List<FieldDecl> getFields() { return fields; }
    public List<ConstructorDecl> getConstructors() { return constructors; }
    public List<MethodDecl> getMethods() { return methods; }
    
    public boolean hasBaseClass() { return baseName != null; }
    
    public ClassDecl getBaseClass() { return baseClass; }
    public void setBaseClass(ClassDecl baseClass) { this.baseClass = baseClass; }
    
    public Type asType() {
        return Type.classType(name);
    }
    
    /**
     * Get a field by name (including inherited fields)
     */
    public FieldDecl getField(String name) {
        if (allFields != null) {
            return allFields.get(name);
        }
        // Fallback before semantic analysis
        for (FieldDecl f : fields) {
            if (f.getName().equals(name)) return f;
        }
        if (baseClass != null) {
            return baseClass.getField(name);
        }
        return null;
    }
    
    /**
     * Get a method by signature (including inherited methods)
     */
    public MethodDecl getMethod(String signature) {
        if (allMethods != null) {
            return allMethods.get(signature);
        }
        // Fallback before semantic analysis
        for (MethodDecl m : methods) {
            if (m.getSignature().equals(signature)) return m;
        }
        if (baseClass != null) {
            return baseClass.getMethod(signature);
        }
        return null;
    }
    
    /**
     * Find a method by name (for finding overloads)
     */
    public List<MethodDecl> findMethodsByName(String name) {
        List<MethodDecl> result = new ArrayList<>();
        if (allMethods != null) {
            for (MethodDecl m : allMethods.values()) {
                if (m.getName().equals(name)) {
                    result.add(m);
                }
            }
        } else {
            for (MethodDecl m : methods) {
                if (m.getName().equals(name)) {
                    result.add(m);
                }
            }
            if (baseClass != null) {
                result.addAll(baseClass.findMethodsByName(name));
            }
        }
        return result;
    }
    
    /**
     * Get a constructor by signature
     */
    public ConstructorDecl getConstructor(String signature) {
        for (ConstructorDecl c : constructors) {
            if (c.getSignature().equals(signature)) return c;
        }
        return null;
    }
    
    /**
     * Get the default constructor (parameterless)
     */
    public ConstructorDecl getDefaultConstructor() {
        for (ConstructorDecl c : constructors) {
            if (c.isDefault()) return c;
        }
        return null;
    }
    
    /**
     * Check if a method is virtual in the hierarchy
     */
    public boolean isMethodVirtual(String signature) {
        if (virtualTable != null) {
            Boolean isVirtual = virtualTable.get(signature);
            return isVirtual != null && isVirtual;
        }
        // Fallback
        MethodDecl m = getMethod(signature);
        return m != null && m.isVirtual();
    }
    
    /**
     * Initialize the resolved fields/methods/virtual table
     * Called during semantic analysis
     */
    public void initializeResolved() {
        allFields = new LinkedHashMap<>();
        allMethods = new LinkedHashMap<>();
        virtualTable = new HashMap<>();
        
        // First, add inherited members
        if (baseClass != null) {
            baseClass.initializeResolvedIfNeeded();
            allFields.putAll(baseClass.allFields);
            allMethods.putAll(baseClass.allMethods);
            virtualTable.putAll(baseClass.virtualTable);
        }
        
        // Add own fields
        for (FieldDecl f : fields) {
            allFields.put(f.getName(), f);
        }
        
        // Add own methods (may override inherited)
        for (MethodDecl m : methods) {
            String sig = m.getSignature();
            
            // Check if we're overriding a virtual method
            Boolean wasVirtual = virtualTable.get(sig);
            if (wasVirtual != null && wasVirtual) {
                m.setInheritedVirtual(true);
            }
            
            // Update virtual table
            if (m.isVirtual()) {
                virtualTable.put(sig, true);
            }
            
            allMethods.put(sig, m);
        }
    }
    
    private void initializeResolvedIfNeeded() {
        if (allFields == null) {
            initializeResolved();
        }
    }
    
    public Map<String, FieldDecl> getAllFields() {
        initializeResolvedIfNeeded();
        return allFields;
    }
    
    public Map<String, MethodDecl> getAllMethods() {
        initializeResolvedIfNeeded();
        return allMethods;
    }
    
    /**
     * Check if this class is a subclass of another class
     */
    public boolean isSubclassOf(ClassDecl other) {
        if (this == other) return true;
        if (baseClass != null) {
            return baseClass.isSubclassOf(other);
        }
        return false;
    }
    
    /**
     * Check if this class is a subclass of another class (by name)
     */
    public boolean isSubclassOf(String className) {
        if (this.name.equals(className)) return true;
        if (baseClass != null) {
            return baseClass.isSubclassOf(className);
        }
        return false;
    }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitClassDecl(this);
    }
}
