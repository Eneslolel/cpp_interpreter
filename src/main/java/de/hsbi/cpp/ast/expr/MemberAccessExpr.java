package de.hsbi.cpp.ast.expr;

import de.hsbi.cpp.ast.ASTVisitor;
import de.hsbi.cpp.ast.decl.FieldDecl;

public class MemberAccessExpr extends Expr {
    private final Expr object;
    private final String memberName;
    private FieldDecl resolvedField; // set during semantic analysis
    
    public MemberAccessExpr(Expr object, String memberName, int line, int column) {
        super(line, column);
        this.object = object;
        this.memberName = memberName;
        this.isLValue = true; // Field access is an l-value
    }
    
    public Expr getObject() { return object; }
    public String getMemberName() { return memberName; }
    
    public FieldDecl getResolvedField() { return resolvedField; }
    public void setResolvedField(FieldDecl field) { this.resolvedField = field; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitMemberAccessExpr(this);
    }
}
