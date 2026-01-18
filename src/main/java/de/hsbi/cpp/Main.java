package de.hsbi.cpp;

import de.hsbi.cpp.ast.*;
import de.hsbi.cpp.parser.*;
import de.hsbi.cpp.semantic.*;
import de.hsbi.cpp.interpreter.*;
import de.hsbi.cpp.repl.REPL;

import java.io.*;
import java.nio.file.*;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            // Start REPL mode
            REPL repl = new REPL();
            repl.run();
        } else if (args.length == 1) {
            // Execute file
            String filename = args[0];
            try {
                executeFile(filename);
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        } else if (args.length == 2 && args[0].equals("-i")) {
            // Load file and start REPL
            String filename = args[1];
            try {
                REPL repl = new REPL();
                repl.loadFile(filename);
                repl.run();
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        } else {
            printUsage();
            System.exit(1);
        }
    }
    
    public static void executeFile(String filename) throws IOException {
        String code = new String(Files.readAllBytes(Paths.get(filename)));
        
        try {
            // Parse
            Parser parser = new Parser(code);
            Program program = parser.parseProgram();
            
            // Semantic analysis
            SemanticAnalyzer analyzer = new SemanticAnalyzer();
            analyzer.analyze(program);
            
            // Interpret
            Interpreter interpreter = new Interpreter(analyzer.getGlobalScope());
            interpreter.interpret(program);
            
        } catch (Parser.ParseException e) {
            System.err.println("Parse error: " + e.getMessage());
            System.exit(1);
        } catch (SemanticError e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } catch (RuntimeError e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }
    
    private static void printUsage() {
        System.out.println("C++ Subset Interpreter");
        System.out.println();
        System.out.println("Usage:");
        System.out.println("  java -jar cpp-interpreter.jar              Start REPL");
        System.out.println("  java -jar cpp-interpreter.jar <file>       Execute file");
        System.out.println("  java -jar cpp-interpreter.jar -i <file>    Load file and start REPL");

    }
}
