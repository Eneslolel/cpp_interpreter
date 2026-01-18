# C++ Subset Interpreter

Ein Interpreter für eine Teilmenge von C++, implementiert in Java.

## Features

### Unterstützte Sprachfeatures

- **Primitive Typen**: `int`, `bool`, `char`, `string`, `void`
- **Variablen**: Mit und ohne Initialisierung
- **Referenzen**: `T& x` (müssen initialisiert werden)
- **Operatoren**:
  - Arithmetisch: `+`, `-`, `*`, `/`, `%`
  - Vergleich: `<`, `<=`, `>`, `>=`, `==`, `!=`
  - Logisch: `&&`, `||`, `!` (mit Short-Circuit-Evaluation)
  - Zuweisung: `=`
- **Kontrollstrukturen**: `if-else`, `while`
- **Funktionen**: Mit Überladung (exact match)
- **Klassen**:
  - Felder und Methoden
  - Konstruktoren (mit Überladung)
  - Einfache Vererbung (`: public Base`)
  - Virtuelle Methoden (`virtual`)
  - Dynamischer Dispatch über Referenzen
  - Slicing bei Wertzuweisung
- **Built-in Funktionen**: `print_int`, `print_bool`, `print_char`, `print_string`
- **Kommentare**: `//`, `/* */`, `#` (Präprozessor-Zeilen)

### Nicht unterstützt

- Pointer, Arrays, Templates
- Casts, `++`, `--`, `+=` etc.
- Mehrfachvererbung
- `static`, `const`, `friend`
- Namespaces, `this`
- Globale Variablen
- Rückgabe von Referenzen
- `break`, `continue`

## Build

### Voraussetzungen

- JDK 11 oder höher

### Mit Maven

```bash
mvn clean package
```

Das JAR wird erstellt unter: `target/cpp-interpreter-1.0-SNAPSHOT.jar`

### Ohne Maven

Linux/macOS:
```bash
chmod +x build.sh
./build.sh
```

Windows:
```batch
build.bat
```

Das JAR wird erstellt unter: `build/cpp-interpreter.jar`

## Verwendung

### Datei ausführen

```bash
java -jar cpp-interpreter.jar tests/pos/GOLD01_basics.cpp
```

### REPL starten

```bash
java -jar cpp-interpreter.jar
```

### Datei laden und REPL starten

```bash
java -jar cpp-interpreter.jar -i tests/pos/GOLD01_basics.cpp
```

## Tests ausführen

Die Tests befinden sich im `tests/` Verzeichnis:
- `tests/pos/`: Positive Tests (sollten erfolgreich ausgeführt werden)
- `tests/neg/`: Negative Tests (sollten Fehler erzeugen)

Beispiel für einen Test:
```bash
java -jar cpp-interpreter.jar tests/pos/GOLD01_basics.cpp
```

### Erwartete Ausgabe vergleichen

Jede positive Testdatei enthält am Ende einen `/* EXPECT: ... */` Block mit der erwarteten Ausgabe.

## Projektstruktur

```
cpp-interpreter/
├── src/main/java/de/hsbi/cpp/
│   ├── Main.java                 # Einstiegspunkt
│   ├── ast/                      # AST-Knoten
│   │   ├── decl/                 # Deklarationen (Klassen, Funktionen, etc.)
│   │   ├── stmt/                 # Statements (if, while, etc.)
│   │   └── expr/                 # Ausdrücke (BinaryExpr, etc.)
│   ├── parser/                   # Lexer und Parser
│   ├── semantic/                 # Semantische Analyse
│   ├── interpreter/              # Interpreter
│   ├── runtime/                  # Laufzeitwerte
│   └── repl/                     # REPL-Implementierung
├── tests/                        # Testdateien
├── pom.xml                       # Maven-Konfiguration
├── build.sh                      # Build-Skript (Linux/macOS)
└── build.bat                     # Build-Skript (Windows)
```

## Semantische Regeln

- **Keine impliziten Typkonvertierungen** (außer zu `bool` in Bedingungen)
- **Define-before-use** für Variablen in Funktionen
- **Define-after-use** für Funktionen und Klassen (Multi-Pass-Analyse)
- **LValues**: Nur benannte Variablen und Feldezugriffe
- **Referenzen**: Müssen mit LValue initialisiert werden, kein Rebinding
- **Vererbung**: Impliziter Aufruf des Basis-Default-Konstruktors
- **Polymorphie**: Dynamischer Dispatch nur bei virtuellen Methoden über Referenzen

## Beispiel

```cpp
#include "hsbi_runtime.h"

class Counter {
public:
    int n;
    Counter() { n = 0; }
    Counter(int start) { n = start; }
    void inc() { n = n + 1; }
    int get() { return n; }
};

int main() {
    Counter c = Counter(5);
    c.inc();
    print_int(c.get());  // Ausgabe: 6
    return 0;
}
```
