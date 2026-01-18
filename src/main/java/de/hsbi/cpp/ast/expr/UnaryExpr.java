package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;

public class UnaryExpr extends Expr {
    public enum Operator {
        PLUS("+"), MINUS("-"), NOT("!");
        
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
    private final Expr operand;
    
    public UnaryExpr(Operator operator, Expr operand, int line, int column) {
        super(line, column);
        this.operator = operator;
        this.operand = operand;
        this.isLValue = false;
    }
    
    public Operator getOperator() { return operator; }
    public Expr getOperand() { return operand; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitUnaryExpr(this);
    }
}
