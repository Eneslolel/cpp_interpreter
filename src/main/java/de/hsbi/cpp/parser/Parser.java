package de.hsbi.cpp.parser;

import de.hsbi.cpp.ast.*;
import de.hsbi.cpp.ast.decl.*;
import de.hsbi.cpp.ast.stmt.*;
import de.hsbi.cpp.ast.expr.*;

import java.util.*;

public class Parser {
    private final List<Token> tokens;
    private int current = 0;
    
    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }
    
    public Parser(String source) {
        this.tokens = new Lexer(source).tokenize();
    }
    
    // ===================== Helpers =====================
    
    private Token peek() {
        return tokens.get(current);
    }
    
    private Token previous() {
        return tokens.get(current - 1);
    }
    
    private boolean isAtEnd() {
        return peek().getType() == Token.Type.EOF;
    }
    
    private Token advance() {
        if (!isAtEnd()) current++;
        return previous();
    }
    
    private boolean check(Token.Type type) {
        if (isAtEnd()) return false;
        return peek().getType() == type;
    }
    
    private boolean match(Token.Type... types) {
        for (Token.Type type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }
    
    private Token consume(Token.Type type, String message) {
        if (check(type)) return advance();
        throw error(peek(), message);
    }
    
    private ParseException error(Token token, String message) {
        return new ParseException(message + " at line " + token.getLine() + ":" + token.getColumn() + 
                                 " (got " + token.getType() + ")");
    }
    
    // ===================== Program =====================
    
    public Program parseProgram() {
        List<ClassDecl> classes = new ArrayList<>();
        List<FunctionDecl> functions = new ArrayList<>();
        FunctionDecl mainFunction = null;
        
        while (!isAtEnd()) {
            if (check(Token.Type.CLASS)) {
                classes.add(parseClassDecl());
            } else if (isMainFunction()) {
                mainFunction = parseMainFunction();
            } else if (isTypeStart()) {
                functions.add(parseFunctionDecl());
            } else {
                throw error(peek(), "Expected class or function declaration");
            }
        }
        
        return new Program(classes, functions, mainFunction);
    }
    
    private boolean isMainFunction() {
        // Check for "int main(" or "void main("
        if (!check(Token.Type.INT) && !check(Token.Type.VOID)) return false;
        int saved = current;
        advance();
        boolean isMain = check(Token.Type.IDENTIFIER) && peek().getValue().equals("main");
        current = saved;
        return isMain;
    }
    
    private boolean isTypeStart() {
        return check(Token.Type.INT) || check(Token.Type.BOOL) || check(Token.Type.CHAR) ||
               check(Token.Type.STRING) || check(Token.Type.VOID) || check(Token.Type.IDENTIFIER);
    }
    
    private FunctionDecl parseMainFunction() {
        Token typeToken = advance(); // int or void
        Type returnType = typeToken.getType() == Token.Type.INT ? Type.intType() : Type.voidType();
        Token nameToken = consume(Token.Type.IDENTIFIER, "Expected 'main'");
        consume(Token.Type.LPAREN, "Expected '(' after main");
        consume(Token.Type.RPAREN, "Expected ')' after main(");
        BlockStmt body = parseBlock();
        return new FunctionDecl("main", returnType, new ArrayList<>(), body, true,
                               nameToken.getLine(), nameToken.getColumn());
    }
    
    // ===================== Class =====================
    
    public ClassDecl parseClassDecl() {
        Token classToken = consume(Token.Type.CLASS, "Expected 'class'");
        Token nameToken = consume(Token.Type.IDENTIFIER, "Expected class name");
        
        String baseName = null;
        if (match(Token.Type.COLON)) {
            consume(Token.Type.PUBLIC, "Expected 'public' in inheritance");
            baseName = consume(Token.Type.IDENTIFIER, "Expected base class name").getValue();
        }
        
        consume(Token.Type.LBRACE, "Expected '{' after class name");
        consume(Token.Type.PUBLIC, "Expected 'public'");
        consume(Token.Type.COLON, "Expected ':' after public");
        
        List<FieldDecl> fields = new ArrayList<>();
        List<ConstructorDecl> constructors = new ArrayList<>();
        List<MethodDecl> methods = new ArrayList<>();
        
        while (!check(Token.Type.RBRACE) && !isAtEnd()) {
            parseClassMember(nameToken.getValue(), fields, constructors, methods);
        }
        
        consume(Token.Type.RBRACE, "Expected '}' after class body");
        consume(Token.Type.SEMI, "Expected ';' after class definition");
        
        return new ClassDecl(nameToken.getValue(), baseName, fields, constructors, methods,
                            classToken.getLine(), classToken.getColumn());
    }
    
    private void parseClassMember(String className, List<FieldDecl> fields, 
                                  List<ConstructorDecl> constructors, List<MethodDecl> methods) {
        boolean isVirtual = match(Token.Type.VIRTUAL);
        
        // Check if it's a constructor (name matches class name and no return type)
        if (check(Token.Type.IDENTIFIER) && peek().getValue().equals(className)) {
            // Look ahead to see if this is a constructor
            int saved = current;
            advance(); // name
            if (check(Token.Type.LPAREN)) {
                current = saved;
                constructors.add(parseConstructorDecl());
                return;
            }
            current = saved;
        }
        
        Type type = parseType();
        Token nameToken = consume(Token.Type.IDENTIFIER, "Expected member name");
        
        if (check(Token.Type.LPAREN)) {
            // Method
            methods.add(parseMethodDecl(type, nameToken, isVirtual));
        } else {
            // Field
            if (isVirtual) {
                throw error(nameToken, "Fields cannot be virtual");
            }
            consume(Token.Type.SEMI, "Expected ';' after field declaration");
            fields.add(new FieldDecl(nameToken.getValue(), type, nameToken.getLine(), nameToken.getColumn()));
        }
    }
    
    private ConstructorDecl parseConstructorDecl() {
        Token nameToken = consume(Token.Type.IDENTIFIER, "Expected constructor name");
        consume(Token.Type.LPAREN, "Expected '(' after constructor name");
        List<Parameter> params = parseParameterList();
        consume(Token.Type.RPAREN, "Expected ')' after parameters");
        BlockStmt body = parseBlock();
        return new ConstructorDecl(nameToken.getValue(), params, body, 
                                  nameToken.getLine(), nameToken.getColumn());
    }
    
    private MethodDecl parseMethodDecl(Type returnType, Token nameToken, boolean isVirtual) {
        consume(Token.Type.LPAREN, "Expected '(' after method name");
        List<Parameter> params = parseParameterList();
        consume(Token.Type.RPAREN, "Expected ')' after parameters");
        BlockStmt body = parseBlock();
        return new MethodDecl(nameToken.getValue(), returnType, params, body, isVirtual,
                             nameToken.getLine(), nameToken.getColumn());
    }
    
    // ===================== Function =====================
    
    public FunctionDecl parseFunctionDecl() {
        Type returnType = parseType();
        Token nameToken = consume(Token.Type.IDENTIFIER, "Expected function name");
        consume(Token.Type.LPAREN, "Expected '(' after function name");
        List<Parameter> params = parseParameterList();
        consume(Token.Type.RPAREN, "Expected ')' after parameters");
        BlockStmt body = parseBlock();
        return new FunctionDecl(nameToken.getValue(), returnType, params, body, false,
                               nameToken.getLine(), nameToken.getColumn());
    }
    
    private List<Parameter> parseParameterList() {
        List<Parameter> params = new ArrayList<>();
        
        if (!check(Token.Type.RPAREN)) {
            do {
                Type type = parseType();
                boolean isRef = match(Token.Type.AMP);
                Token nameToken = consume(Token.Type.IDENTIFIER, "Expected parameter name");
                params.add(new Parameter(nameToken.getValue(), type, isRef, 
                                        nameToken.getLine(), nameToken.getColumn()));
            } while (match(Token.Type.COMMA));
        }
        
        return params;
    }
    
    // ===================== Type =====================
    
    public Type parseType() {
        if (match(Token.Type.INT)) return Type.intType();
        if (match(Token.Type.BOOL)) return Type.boolType();
        if (match(Token.Type.CHAR)) return Type.charType();
        if (match(Token.Type.STRING)) return Type.stringType();
        if (match(Token.Type.VOID)) return Type.voidType();
        if (check(Token.Type.IDENTIFIER)) {
            Token nameToken = advance();
            return Type.classType(nameToken.getValue());
        }
        throw error(peek(), "Expected type");
    }
    
    // ===================== Statement =====================
    
    public BlockStmt parseBlock() {
        Token braceToken = consume(Token.Type.LBRACE, "Expected '{'");
        List<Stmt> statements = new ArrayList<>();
        
        while (!check(Token.Type.RBRACE) && !isAtEnd()) {
            statements.add(parseStatement());
        }
        
        consume(Token.Type.RBRACE, "Expected '}'");
        return new BlockStmt(statements, braceToken.getLine(), braceToken.getColumn());
    }
    
    public Stmt parseStatement() {
        if (check(Token.Type.LBRACE)) {
            return parseBlock();
        }
        if (check(Token.Type.IF)) {
            return parseIfStatement();
        }
        if (check(Token.Type.WHILE)) {
            return parseWhileStatement();
        }
        if (check(Token.Type.RETURN)) {
            return parseReturnStatement();
        }
        if (isVariableDecl()) {
            return parseVariableDecl();
        }
        return parseExpressionStatement();
    }
    
    private boolean isVariableDecl() {
        if (!isTypeStart()) return false;
        
        // Look ahead to distinguish variable decl from expression
        int saved = current;
        try {
            parseType();
            if (match(Token.Type.AMP)) {
                // Reference type
            }
            if (check(Token.Type.IDENTIFIER)) {
                advance();
                // If followed by ; or =, it's a variable declaration
                if (check(Token.Type.SEMI) || check(Token.Type.ASSIGN)) {
                    return true;
                }
            }
        } catch (Exception e) {
            // Not a valid type, so not a variable declaration
        } finally {
            current = saved;
        }
        return false;
    }
    
    private VarDeclStmt parseVariableDecl() {
        Type type = parseType();
        boolean isRef = match(Token.Type.AMP);
        Token nameToken = consume(Token.Type.IDENTIFIER, "Expected variable name");
        
        Expr initializer = null;
        if (match(Token.Type.ASSIGN)) {
            initializer = parseExpression();
        }
        
        consume(Token.Type.SEMI, "Expected ';' after variable declaration");
        return new VarDeclStmt(nameToken.getValue(), type, isRef, initializer,
                              nameToken.getLine(), nameToken.getColumn());
    }
    
    private IfStmt parseIfStatement() {
        Token ifToken = consume(Token.Type.IF, "Expected 'if'");
        consume(Token.Type.LPAREN, "Expected '(' after if");
        Expr condition = parseExpression();
        consume(Token.Type.RPAREN, "Expected ')' after condition");
        Stmt thenBranch = parseStatement();
        Stmt elseBranch = null;
        if (match(Token.Type.ELSE)) {
            elseBranch = parseStatement();
        }
        return new IfStmt(condition, thenBranch, elseBranch, ifToken.getLine(), ifToken.getColumn());
    }
    
    private WhileStmt parseWhileStatement() {
        Token whileToken = consume(Token.Type.WHILE, "Expected 'while'");
        consume(Token.Type.LPAREN, "Expected '(' after while");
        Expr condition = parseExpression();
        consume(Token.Type.RPAREN, "Expected ')' after condition");
        Stmt body = parseStatement();
        return new WhileStmt(condition, body, whileToken.getLine(), whileToken.getColumn());
    }
    
    private ReturnStmt parseReturnStatement() {
        Token returnToken = consume(Token.Type.RETURN, "Expected 'return'");
        Expr value = null;
        if (!check(Token.Type.SEMI)) {
            value = parseExpression();
        }
        consume(Token.Type.SEMI, "Expected ';' after return");
        return new ReturnStmt(value, returnToken.getLine(), returnToken.getColumn());
    }
    
    private ExprStmt parseExpressionStatement() {
        Expr expr = parseExpression();
        consume(Token.Type.SEMI, "Expected ';' after expression");
        return new ExprStmt(expr, expr.getLine(), expr.getColumn());
    }
    
    // ===================== Expression =====================
    
    public Expr parseExpression() {
        return parseAssignment();
    }
    
    private Expr parseAssignment() {
        Expr left = parseOr();
        
        if (match(Token.Type.ASSIGN)) {
            Expr right = parseAssignment();
            return new AssignExpr(left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseOr() {
        Expr left = parseAnd();
        
        while (match(Token.Type.OR)) {
            Expr right = parseAnd();
            left = new BinaryExpr(BinaryExpr.Operator.OR, left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseAnd() {
        Expr left = parseEquality();
        
        while (match(Token.Type.AND)) {
            Expr right = parseEquality();
            left = new BinaryExpr(BinaryExpr.Operator.AND, left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseEquality() {
        Expr left = parseComparison();
        
        while (match(Token.Type.EQ, Token.Type.NE)) {
            Token op = previous();
            Expr right = parseComparison();
            BinaryExpr.Operator operator = op.getType() == Token.Type.EQ ? 
                BinaryExpr.Operator.EQ : BinaryExpr.Operator.NE;
            left = new BinaryExpr(operator, left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseComparison() {
        Expr left = parseAdditive();
        
        while (match(Token.Type.LT, Token.Type.LE, Token.Type.GT, Token.Type.GE)) {
            Token op = previous();
            Expr right = parseAdditive();
            BinaryExpr.Operator operator;
            switch (op.getType()) {
                case LT: operator = BinaryExpr.Operator.LT; break;
                case LE: operator = BinaryExpr.Operator.LE; break;
                case GT: operator = BinaryExpr.Operator.GT; break;
                default: operator = BinaryExpr.Operator.GE; break;
            }
            left = new BinaryExpr(operator, left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseAdditive() {
        Expr left = parseMultiplicative();
        
        while (match(Token.Type.PLUS, Token.Type.MINUS)) {
            Token op = previous();
            Expr right = parseMultiplicative();
            BinaryExpr.Operator operator = op.getType() == Token.Type.PLUS ? 
                BinaryExpr.Operator.ADD : BinaryExpr.Operator.SUB;
            left = new BinaryExpr(operator, left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseMultiplicative() {
        Expr left = parseUnary();
        
        while (match(Token.Type.STAR, Token.Type.SLASH, Token.Type.MOD)) {
            Token op = previous();
            Expr right = parseUnary();
            BinaryExpr.Operator operator;
            switch (op.getType()) {
                case STAR: operator = BinaryExpr.Operator.MUL; break;
                case SLASH: operator = BinaryExpr.Operator.DIV; break;
                default: operator = BinaryExpr.Operator.MOD; break;
            }
            left = new BinaryExpr(operator, left, right, left.getLine(), left.getColumn());
        }
        
        return left;
    }
    
    private Expr parseUnary() {
        if (match(Token.Type.NOT)) {
            Token op = previous();
            Expr operand = parseUnary();
            return new UnaryExpr(UnaryExpr.Operator.NOT, operand, op.getLine(), op.getColumn());
        }
        if (match(Token.Type.MINUS)) {
            Token op = previous();
            Expr operand = parseUnary();
            return new UnaryExpr(UnaryExpr.Operator.MINUS, operand, op.getLine(), op.getColumn());
        }
        if (match(Token.Type.PLUS)) {
            Token op = previous();
            Expr operand = parseUnary();
            return new UnaryExpr(UnaryExpr.Operator.PLUS, operand, op.getLine(), op.getColumn());
        }
        return parsePostfix();
    }
    
    private Expr parsePostfix() {
        Expr expr = parsePrimary();
        
        while (true) {
            if (match(Token.Type.DOT)) {
                Token nameToken = consume(Token.Type.IDENTIFIER, "Expected member name after '.'");
                
                if (check(Token.Type.LPAREN)) {
                    // Method call
                    consume(Token.Type.LPAREN, "Expected '('");
                    List<Expr> args = parseArgumentList();
                    consume(Token.Type.RPAREN, "Expected ')'");
                    expr = new MethodCallExpr(expr, nameToken.getValue(), args, 
                                             expr.getLine(), expr.getColumn());
                } else {
                    // Field access
                    expr = new MemberAccessExpr(expr, nameToken.getValue(), 
                                               expr.getLine(), expr.getColumn());
                }
            } else {
                break;
            }
        }
        
        return expr;
    }
    
    private Expr parsePrimary() {
        // Literals
        if (match(Token.Type.INT_LITERAL)) {
            Token token = previous();
            return new LiteralExpr(LiteralExpr.Kind.INT, Integer.parseInt(token.getValue()),
                                  token.getLine(), token.getColumn());
        }
        if (match(Token.Type.CHAR_LITERAL)) {
            Token token = previous();
            char value = token.getValue().isEmpty() ? '\0' : token.getValue().charAt(0);
            return new LiteralExpr(LiteralExpr.Kind.CHAR, value, token.getLine(), token.getColumn());
        }
        if (match(Token.Type.STRING_LITERAL)) {
            Token token = previous();
            return new LiteralExpr(LiteralExpr.Kind.STRING, token.getValue(),
                                  token.getLine(), token.getColumn());
        }
        if (match(Token.Type.TRUE)) {
            Token token = previous();
            return new LiteralExpr(LiteralExpr.Kind.BOOL, true, token.getLine(), token.getColumn());
        }
        if (match(Token.Type.FALSE)) {
            Token token = previous();
            return new LiteralExpr(LiteralExpr.Kind.BOOL, false, token.getLine(), token.getColumn());
        }
        
        // Parenthesized expression
        if (match(Token.Type.LPAREN)) {
            Expr expr = parseExpression();
            consume(Token.Type.RPAREN, "Expected ')' after expression");
            return expr;
        }
        
        // Identifier, function call, or constructor call
        if (check(Token.Type.IDENTIFIER)) {
            Token nameToken = advance();
            
            if (check(Token.Type.LPAREN)) {
                // Function call or constructor call
                consume(Token.Type.LPAREN, "Expected '('");
                List<Expr> args = parseArgumentList();
                consume(Token.Type.RPAREN, "Expected ')'");
                
                // We'll determine if it's a constructor or function call during semantic analysis
                return new CallExpr(nameToken.getValue(), args, 
                                   nameToken.getLine(), nameToken.getColumn());
            }
            
            // Simple identifier
            return new IdentifierExpr(nameToken.getValue(), nameToken.getLine(), nameToken.getColumn());
        }
        
        throw error(peek(), "Expected expression");
    }
    
    private List<Expr> parseArgumentList() {
        List<Expr> args = new ArrayList<>();
        
        if (!check(Token.Type.RPAREN)) {
            do {
                args.add(parseExpression());
            } while (match(Token.Type.COMMA));
        }
        
        return args;
    }
    
    // ===================== Exception =====================
    
    public static class ParseException extends RuntimeException {
        public ParseException(String message) {
            super(message);
        }
    }
}
