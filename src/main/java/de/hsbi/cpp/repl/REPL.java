package de.hsbi.cpp.repl;

import de.hsbi.cpp.ast.*;
import de.hsbi.cpp.ast.decl.*;
import de.hsbi.cpp.ast.stmt.*;
import de.hsbi.cpp.ast.expr.*;
import de.hsbi.cpp.parser.*;
import de.hsbi.cpp.semantic.*;
import de.hsbi.cpp.interpreter.*;
import de.hsbi.cpp.runtime.*;

import java.io.*;
import java.util.*;

public class REPL {
    private final Scope globalScope;
    private final SemanticAnalyzer analyzer;
    private final Interpreter interpreter;
    private final Environment sessionEnv;
    private final PrintStream out;
    private final BufferedReader in;
    
    public REPL() {
        this(System.in, System.out);
    }
    
    public REPL(InputStream input, PrintStream output) {
        this.out = output;
        this.in = new BufferedReader(new InputStreamReader(input));
        this.globalScope = new Scope(null, "global");
        registerBuiltins();
        this.analyzer = new SemanticAnalyzer(globalScope);
        this.interpreter = new Interpreter(globalScope);
        this.interpreter.setOutput(output);
        this.sessionEnv = new Environment(interpreter.getGlobalEnvironment(), "session");
    }
    
    private void registerBuiltins() {
        registerBuiltin("print_int", Type.voidType(), Type.intType());
        registerBuiltin("print_bool", Type.voidType(), Type.boolType());
        registerBuiltin("print_char", Type.voidType(), Type.charType());
        registerBuiltin("print_string", Type.voidType(), Type.stringType());
    }
    
    private void registerBuiltin(String name, Type returnType, Type paramType) {
        List<Parameter> params = new ArrayList<>();
        params.add(new Parameter("v", paramType, false, 0, 0));
        FunctionDecl func = new FunctionDecl(name, returnType, params, null, false, 0, 0);
        globalScope.defineFunction(func);
    }
    
    /**
     * Load and execute a file before starting interactive mode
     */
    public void loadFile(String filename) throws IOException {
        String code = readFile(filename);
        
        try {
            // Parse the file
            Parser parser = new Parser(code);
            Program program = parser.parseProgram();
            
            // Semantic analysis
            analyzer.analyze(program);
            
            // Execute main function
            interpreter.interpret(program);
            
        } catch (Exception e) {
            out.println("Error loading file: " + e.getMessage());
            throw e;
        }
    }
    
    private String readFile(String filename) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }
    
    /**
     * Start the interactive REPL
     */
    public void run() {
        out.println("C++ Interpreter REPL");
        out.println("Type 'exit' or 'quit' to exit, 'help' for help.");
        out.println();
        
        StringBuilder buffer = new StringBuilder();
        boolean multiLine = false;
        
        while (true) {
            try {
                if (multiLine) {
                    out.print("... ");
                } else {
                    out.print(">>> ");
                }
                out.flush();
                
                String line = in.readLine();
                if (line == null) {
                    break;
                }
                
                line = line.trim();
                
                // Check for special commands
                if (!multiLine && (line.equals("exit") || line.equals("quit"))) {
                    break;
                }
                
                if (!multiLine && line.equals("help")) {
                    printHelp();
                    continue;
                }
                
                if (!multiLine && line.isEmpty()) {
                    continue;
                }
                
                buffer.append(line).append("\n");
                
                // Check if we need to continue reading (incomplete input)
                if (needsMoreInput(buffer.toString())) {
                    multiLine = true;
                    continue;
                }
                
                // Process the complete input
                String input = buffer.toString().trim();
                buffer = new StringBuilder();
                multiLine = false;
                
                if (!input.isEmpty()) {
                    processInput(input);
                }
                
            } catch (IOException e) {
                out.println("I/O Error: " + e.getMessage());
            }
        }
        
        out.println("Goodbye!");
    }
    
    private boolean needsMoreInput(String input) {
        // Count braces to determine if input is complete
        int braces = 0;
        boolean inString = false;
        boolean inChar = false;
        boolean escape = false;
        
        for (char c : input.toCharArray()) {
            if (escape) {
                escape = false;
                continue;
            }
            
            if (c == '\\') {
                escape = true;
                continue;
            }
            
            if (c == '"' && !inChar) {
                inString = !inString;
            } else if (c == '\'' && !inString) {
                inChar = !inChar;
            } else if (!inString && !inChar) {
                if (c == '{') braces++;
                else if (c == '}') braces--;
            }
        }
        
        return braces > 0;
    }
    
    private void processInput(String input) {
        try {
            // Try to parse as different constructs
            
            // Check if it's a class definition
            if (input.startsWith("class ")) {
                processClassDefinition(input);
                return;
            }
            
            // Check if it's a function definition
            if (looksLikeFunctionDefinition(input)) {
                processFunctionDefinition(input);
                return;
            }
            
            // Otherwise, treat it as a statement
            processStatement(input);
            
        } catch (SemanticError e) {
            out.println("Semantic Error: " + e.getMessage());
        } catch (RuntimeError e) {
            out.println("Runtime Error: " + e.getMessage());
        } catch (Parser.ParseException e) {
            out.println("Parse Error: " + e.getMessage());
        } catch (Exception e) {
            out.println("Error: " + e.getMessage());
        }
    }
    
    private boolean looksLikeFunctionDefinition(String input) {
        // Simple heuristic: starts with a type and has parens and braces
        String[] types = {"int", "bool", "char", "string", "void"};
        for (String type : types) {
            if (input.startsWith(type + " ") && input.contains("(") && input.contains("{")) {
                return true;
            }
        }
        return false;
    }
    
    private void processClassDefinition(String input) {
        Parser parser = new Parser(input);
        ClassDecl cls = parser.parseClassDecl();
        
        // Semantic analysis and registration
        analyzer.analyzeClassREPL(cls);
        
        out.println("Class '" + cls.getName() + "' defined.");
    }
    
    private void processFunctionDefinition(String input) {
        Parser parser = new Parser(input);
        FunctionDecl func = parser.parseFunctionDecl();
        
        // Semantic analysis and registration
        analyzer.analyzeFunctionREPL(func);
        
        out.println("Function '" + func.getName() + "' defined.");
    }
    
    private void processStatement(String input) {
        // Ensure statement ends with semicolon
        if (!input.endsWith(";") && !input.endsWith("}")) {
            input = input + ";";
        }
        
        // Wrap in a block for parsing
        String wrapped = "int __repl__() { " + input + " }";
        
        Parser parser = new Parser(wrapped);
        FunctionDecl func = parser.parseFunctionDecl();
        BlockStmt block = func.getBody();
        
        // Process each statement
        for (Stmt stmt : block.getStatements()) {
            // Semantic analysis
            analyzer.analyzeREPL(stmt, globalScope);
            
            // Execute
            RuntimeValue result = interpreter.executeInSession(stmt, sessionEnv);
            
            // Print result for expression statements (if not void)
            if (stmt instanceof ExprStmt) {
                ExprStmt exprStmt = (ExprStmt) stmt;
                Expr expr = exprStmt.getExpression();
                
                // Don't print for assignments or void results
                if (!(expr instanceof AssignExpr) && 
                    result != null && 
                    !result.getType().isVoid()) {
                    printValue(result);
                }
            }
        }
    }
    
    private void printValue(RuntimeValue value) {
        Type type = value.getType().asNonReference();
        
        switch (type.getKind()) {
            case INT:
                out.println("= " + value.getInt());
                break;
            case BOOL:
                out.println("= " + (value.getBool() ? "true" : "false"));
                break;
            case CHAR:
                out.println("= '" + value.getChar() + "'");
                break;
            case STRING:
                out.println("= \"" + value.getString() + "\"");
                break;
            case CLASS:
                out.println("= " + type.getClassName() + " object");
                break;
            default:
                break;
        }
    }
    
    private void printHelp() {
        out.println("C++ Interpreter REPL Commands:");
        out.println("  exit, quit    - Exit the REPL");
        out.println("  help          - Show this help message");
        out.println();
        out.println("You can enter:");
        out.println("  - Statements (e.g., int x = 5;)");
        out.println("  - Expressions (e.g., 1 + 2)");
        out.println("  - Function definitions");
        out.println("  - Class definitions");
        out.println();
        out.println("Expression results are automatically printed.");
    }
}
