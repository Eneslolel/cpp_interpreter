package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;

public class BinaryExpr extends Expr {
    public enum Operator {
        ADD("+"), SUB("-"), MUL("*"), DIV("/"), MOD("%"),
        EQ("=="), NE("!="), LT("<"), LE("<="), GT(">"), GE(">="),
        AND("&&"), OR("||");
        
        private final String symbol;
        
        Operator(String symbol) {
            this.symbol = symbol;
        }
        
        public String getSymbol() { return symbol; }
        
        public static Operator fromSymbol(String symbol) {
            for (Operator op : values()) {
                if (op.symbol.equals(symbol)) return op;
            }
            throw new IllegalArgumentException("Unknown operator: " + symbol);
        }
    }
    
    private final Operator operator;
    private final Expr left;
    private final Expr right;
    
    public BinaryExpr(Operator operator, Expr left, Expr right, int line, int column) {
        super(line, column);
        this.operator = operator;
        this.left = left;
        this.right = right;
        this.isLValue = false;
    }
    
    public Operator getOperator() { return operator; }
    public Expr getLeft() { return left; }
    public Expr getRight() { return right; }
    
    public boolean isArithmetic() {
        return operator == Operator.ADD || operator == Operator.SUB ||
               operator == Operator.MUL || operator == Operator.DIV ||
               operator == Operator.MOD;
    }
    
    public boolean isComparison() {
        return operator == Operator.LT || operator == Operator.LE ||
               operator == Operator.GT || operator == Operator.GE;
    }
    
    public boolean isEquality() {
        return operator == Operator.EQ || operator == Operator.NE;
    }
    
    public boolean isLogical() {
        return operator == Operator.AND || operator == Operator.OR;
    }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitBinaryExpr(this);
    }
}
