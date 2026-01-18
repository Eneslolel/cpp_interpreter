package de.hsbi.cpp.parser;

public class Token {
    public enum Type {
        // Keywords
        INT, BOOL, CHAR, STRING, VOID,
        TRUE, FALSE,
        IF, ELSE, WHILE, RETURN,
        CLASS, PUBLIC, VIRTUAL,
        
        // Operators
        PLUS, MINUS, STAR, SLASH, MOD,
        ASSIGN, EQ, NE, LT, LE, GT, GE,
        AND, OR, NOT,
        AMP, DOT,
        
        // Delimiters
        LPAREN, RPAREN, LBRACE, RBRACE,
        SEMI, COMMA, COLON,
        
        // Literals
        INT_LITERAL, CHAR_LITERAL, STRING_LITERAL,
        
        // Identifier
        IDENTIFIER,
        
        // Special
        EOF, ERROR
    }
    
    private final Type type;
    private final String value;
    private final int line;
    private final int column;
    
    public Token(Type type, String value, int line, int column) {
        this.type = type;
        this.value = value;
        this.line = line;
        this.column = column;
    }
    
    public Type getType() { return type; }
    public String getValue() { return value; }
    public int getLine() { return line; }
    public int getColumn() { return column; }
    
    @Override
    public String toString() {
        return type + "(" + value + ") at " + line + ":" + column;
    }
}
