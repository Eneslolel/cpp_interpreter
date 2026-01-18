package de.hsbi.cpp.runtime;

import de.hsbi.cpp.ast.Type;
import de.hsbi.cpp.ast.decl.ClassDecl;

import java.util.LinkedHashMap;
import java.util.Map;

public class RuntimeValue {
    private Type type;
    private Object value;
    private ClassDecl dynamicClass; // For polymorphism - the actual class of the object
    
    public RuntimeValue(Type type, Object value) {
        this.type = type;
        this.value = value;
        this.dynamicClass = null;
    }
    
    public RuntimeValue(Type type, Object value, ClassDecl dynamicClass) {
        this.type = type;
        this.value = value;
        this.dynamicClass = dynamicClass;
    }
    
    public Type getType() { return type; }
    public Object getValue() { return value; }
    public ClassDecl getDynamicClass() { return dynamicClass; }
    
    public void setValue(Object value) { this.value = value; }
    public void setDynamicClass(ClassDecl cls) { this.dynamicClass = cls; }
    
    public int getInt() { return (Integer) value; }
    public boolean getBool() { return (Boolean) value; }
    public char getChar() { return (Character) value; }
    public String getString() { return (String) value; }
    
    @SuppressWarnings("unchecked")
    public Map<String, RuntimeValue> getFields() {
        return (Map<String, RuntimeValue>) value;
    }
    
    public boolean isClass() {
        return type.isClass();
    }
    
    /**
     * Create a deep copy of this value (for value semantics)
     */
    public RuntimeValue copy() {
        if (type.isPrimitive()) {
            return new RuntimeValue(type, value);
        }
        
        if (type.isClass()) {
            Map<String, RuntimeValue> fields = getFields();
            Map<String, RuntimeValue> newFields = new LinkedHashMap<>();
            for (Map.Entry<String, RuntimeValue> entry : fields.entrySet()) {
                newFields.put(entry.getKey(), entry.getValue().copy());
            }
            return new RuntimeValue(type, newFields, dynamicClass);
        }
        
        return new RuntimeValue(type, value);
    }
    
    /**
     * Create a sliced copy (for assigning derived to base)
     */
    public RuntimeValue sliceTo(Type targetType, ClassDecl targetClass) {
        if (!type.isClass() || !targetType.isClass()) {
            return copy();
        }
        
        Map<String, RuntimeValue> fields = getFields();
        Map<String, RuntimeValue> newFields = new LinkedHashMap<>();
        
        // Only copy fields that exist in the target class
        for (String fieldName : targetClass.getAllFields().keySet()) {
            RuntimeValue fieldValue = fields.get(fieldName);
            if (fieldValue != null) {
                newFields.put(fieldName, fieldValue.copy());
            }
        }
        
        // After slicing, the dynamic class is the target class (slicing removes polymorphism)
        return new RuntimeValue(targetType, newFields, targetClass);
    }
    
    /**
     * Copy fields from source into this object (for assignment)
     */
    public void copyFieldsFrom(RuntimeValue source, ClassDecl targetClass) {
        if (!type.isClass() || !source.isClass()) {
            this.value = source.value;
            return;
        }
        
        Map<String, RuntimeValue> thisFields = getFields();
        Map<String, RuntimeValue> sourceFields = source.getFields();
        
        // Only copy fields that exist in the target class
        for (String fieldName : targetClass.getAllFields().keySet()) {
            RuntimeValue sourceField = sourceFields.get(fieldName);
            if (sourceField != null) {
                thisFields.put(fieldName, sourceField.copy());
            }
        }
        
        // After field-wise copy to a base class variable, dynamic class is the static type
        this.dynamicClass = targetClass;
    }
    
    /**
     * Get a field value
     */
    public RuntimeValue getField(String name) {
        return getFields().get(name);
    }
    
    /**
     * Set a field value
     */
    public void setField(String name, RuntimeValue value) {
        getFields().put(name, value);
    }
    
    @Override
    public String toString() {
        if (type.isPrimitive()) {
            return type + ":" + value;
        } else if (type.isClass()) {
            return type.getClassName() + "@" + System.identityHashCode(value);
        }
        return type + ":" + value;
    }
    
    // Static factory methods for default values
    public static RuntimeValue defaultInt() {
        return new RuntimeValue(Type.intType(), 0);
    }
    
    public static RuntimeValue defaultBool() {
        return new RuntimeValue(Type.boolType(), false);
    }
    
    public static RuntimeValue defaultChar() {
        return new RuntimeValue(Type.charType(), '\0');
    }
    
    public static RuntimeValue defaultString() {
        return new RuntimeValue(Type.stringType(), "");
    }
    
    public static RuntimeValue defaultVoid() {
        return new RuntimeValue(Type.voidType(), null);
    }
    
    public static RuntimeValue forType(Type type) {
        switch (type.getKind()) {
            case INT: return defaultInt();
            case BOOL: return defaultBool();
            case CHAR: return defaultChar();
            case STRING: return defaultString();
            case VOID: return defaultVoid();
            default: return null; // Class types need special handling
        }
    }
}
