package de.hsbi.cpp.ast.stmt;

import de.hsbi.cpp.ast.ASTVisitor;

import java.util.List;
import java.util.ArrayList;

public class BlockStmt extends Stmt {
    private final List<Stmt> statements;
    
    public BlockStmt(List<Stmt> statements, int line, int column) {
        super(line, column);
        this.statements = statements != null ? statements : new ArrayList<>();
    }
    
    public List<Stmt> getStatements() { return statements; }
    
    @Override
    public <T> T accept(ASTVisitor<T> visitor) {
        return visitor.visitBlockStmt(this);
    }
}
