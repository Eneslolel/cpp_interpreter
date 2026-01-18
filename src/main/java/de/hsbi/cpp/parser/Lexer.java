package de.hsbi.cpp.parser;

import java.util.*;

public class Lexer {
    private final String source;
    private int pos = 0;
    private int line = 1;
    private int column = 1;
    
    private static final Map<String, Token.Type> KEYWORDS = new HashMap<>();
    
    static {
        KEYWORDS.put("int", Token.Type.INT);
        KEYWORDS.put("bool", Token.Type.BOOL);
        KEYWORDS.put("char", Token.Type.CHAR);
        KEYWORDS.put("string", Token.Type.STRING);
        KEYWORDS.put("void", Token.Type.VOID);
        KEYWORDS.put("true", Token.Type.TRUE);
        KEYWORDS.put("false", Token.Type.FALSE);
        KEYWORDS.put("if", Token.Type.IF);
        KEYWORDS.put("else", Token.Type.ELSE);
        KEYWORDS.put("while", Token.Type.WHILE);
        KEYWORDS.put("return", Token.Type.RETURN);
        KEYWORDS.put("class", Token.Type.CLASS);
        KEYWORDS.put("public", Token.Type.PUBLIC);
        KEYWORDS.put("virtual", Token.Type.VIRTUAL);
    }
    
    public Lexer(String source) {
        this.source = source;
    }
    
    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        
        while (!isAtEnd()) {
            skipWhitespaceAndComments();
            if (isAtEnd()) break;
            
            Token token = nextToken();
            if (token != null) {
                tokens.add(token);
            }
        }
        
        tokens.add(new Token(Token.Type.EOF, "", line, column));
        return tokens;
    }
    
    private boolean isAtEnd() {
        return pos >= source.length();
    }
    
    private char peek() {
        if (isAtEnd()) return '\0';
        return source.charAt(pos);
    }
    
    private char peekNext() {
        if (pos + 1 >= source.length()) return '\0';
        return source.charAt(pos + 1);
    }
    
    private char advance() {
        char c = source.charAt(pos++);
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return c;
    }
    
    private void skipWhitespaceAndComments() {
        while (!isAtEnd()) {
            char c = peek();
            
            if (Character.isWhitespace(c)) {
                advance();
            } else if (c == '/' && peekNext() == '/') {
                // Line comment
                while (!isAtEnd() && peek() != '\n') advance();
            } else if (c == '/' && peekNext() == '*') {
                // Block comment
                advance(); // /
                advance(); // *
                while (!isAtEnd()) {
                    if (peek() == '*' && peekNext() == '/') {
                        advance(); // *
                        advance(); // /
                        break;
                    }
                    advance();
                }
            } else if (c == '#') {
                // Preprocessor directive (treated as comment)
                while (!isAtEnd() && peek() != '\n') advance();
            } else {
                break;
            }
        }
    }
    
    private Token nextToken() {
        int startLine = line;
        int startCol = column;
        char c = advance();
        
        // Single-character tokens
        switch (c) {
            case '(': return new Token(Token.Type.LPAREN, "(", startLine, startCol);
            case ')': return new Token(Token.Type.RPAREN, ")", startLine, startCol);
            case '{': return new Token(Token.Type.LBRACE, "{", startLine, startCol);
            case '}': return new Token(Token.Type.RBRACE, "}", startLine, startCol);
            case ';': return new Token(Token.Type.SEMI, ";", startLine, startCol);
            case ',': return new Token(Token.Type.COMMA, ",", startLine, startCol);
            case ':': return new Token(Token.Type.COLON, ":", startLine, startCol);
            case '.': return new Token(Token.Type.DOT, ".", startLine, startCol);
            case '+': return new Token(Token.Type.PLUS, "+", startLine, startCol);
            case '-': return new Token(Token.Type.MINUS, "-", startLine, startCol);
            case '*': return new Token(Token.Type.STAR, "*", startLine, startCol);
            case '/': return new Token(Token.Type.SLASH, "/", startLine, startCol);
            case '%': return new Token(Token.Type.MOD, "%", startLine, startCol);
        }
        
        // Two-character tokens
        if (c == '=' && peek() == '=') {
            advance();
            return new Token(Token.Type.EQ, "==", startLine, startCol);
        }
        if (c == '=') {
            return new Token(Token.Type.ASSIGN, "=", startLine, startCol);
        }
        
        if (c == '!' && peek() == '=') {
            advance();
            return new Token(Token.Type.NE, "!=", startLine, startCol);
        }
        if (c == '!') {
            return new Token(Token.Type.NOT, "!", startLine, startCol);
        }
        
        if (c == '<' && peek() == '=') {
            advance();
            return new Token(Token.Type.LE, "<=", startLine, startCol);
        }
        if (c == '<') {
            return new Token(Token.Type.LT, "<", startLine, startCol);
        }
        
        if (c == '>' && peek() == '=') {
            advance();
            return new Token(Token.Type.GE, ">=", startLine, startCol);
        }
        if (c == '>') {
            return new Token(Token.Type.GT, ">", startLine, startCol);
        }
        
        if (c == '&' && peek() == '&') {
            advance();
            return new Token(Token.Type.AND, "&&", startLine, startCol);
        }
        if (c == '&') {
            return new Token(Token.Type.AMP, "&", startLine, startCol);
        }
        
        if (c == '|' && peek() == '|') {
            advance();
            return new Token(Token.Type.OR, "||", startLine, startCol);
        }
        
        // Integer literal
        if (Character.isDigit(c)) {
            StringBuilder sb = new StringBuilder();
            sb.append(c);
            while (!isAtEnd() && Character.isDigit(peek())) {
                sb.append(advance());
            }
            return new Token(Token.Type.INT_LITERAL, sb.toString(), startLine, startCol);
        }
        
        // Character literal
        if (c == '\'') {
            StringBuilder sb = new StringBuilder();
            if (peek() == '\\') {
                advance();
                sb.append(escapeChar(advance()));
            } else {
                sb.append(advance());
            }
            if (peek() == '\'') {
                advance();
            }
            return new Token(Token.Type.CHAR_LITERAL, sb.toString(), startLine, startCol);
        }
        
        // String literal
        if (c == '"') {
            StringBuilder sb = new StringBuilder();
            while (!isAtEnd() && peek() != '"') {
                if (peek() == '\\') {
                    advance();
                    sb.append(escapeChar(advance()));
                } else {
                    sb.append(advance());
                }
            }
            if (peek() == '"') {
                advance();
            }
            return new Token(Token.Type.STRING_LITERAL, sb.toString(), startLine, startCol);
        }
        
        // Identifier or keyword
        if (Character.isLetter(c) || c == '_') {
            StringBuilder sb = new StringBuilder();
            sb.append(c);
            while (!isAtEnd() && (Character.isLetterOrDigit(peek()) || peek() == '_')) {
                sb.append(advance());
            }
            String text = sb.toString();
            Token.Type type = KEYWORDS.getOrDefault(text, Token.Type.IDENTIFIER);
            return new Token(type, text, startLine, startCol);
        }
        
        return new Token(Token.Type.ERROR, String.valueOf(c), startLine, startCol);
    }
    
    private char escapeChar(char c) {
        switch (c) {
            case 'n': return '\n';
            case 'r': return '\r';
            case 't': return '\t';
            case '0': return '\0';
            case '\\': return '\\';
            case '"': return '"';
            case '\'': return '\'';
            default: return c;
        }
    }
}
