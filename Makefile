# Makefile for C++ Interpreter
# Usage:
#   make build     - Build the interpreter
#   make test      - Run all tests
#   make test-pos  - Run only positive tests
#   make test-neg  - Run only negative tests
#   make clean     - Clean build artifacts

JAR = build/cpp-interpreter.jar
JAVA = java

# Find all test files
POS_TESTS = $(wildcard tests/pos/*.cpp)
NEG_TESTS = $(wildcard tests/neg/*.cpp)

.PHONY: all build test test-pos test-neg clean

all: build

build:
	@echo "Building interpreter..."
	@./build.sh

$(JAR):
	@./build.sh

test: $(JAR) test-pos test-neg
	@echo ""
	@echo "=== All tests completed ==="

test-pos: $(JAR)
	@echo "=== Running positive tests ==="
	@passed=0; failed=0; \
	for test in $(POS_TESTS); do \
		echo -n "Testing $$test... "; \
		expected=$$(awk '/\/\* *EXPECT/{flag=1; next} /\*\//{if(flag){exit}} flag{print}' $$test); \
		actual=$$($(JAVA) -jar $(JAR) $$test 2>&1); \
		if [ "$$expected" = "$$actual" ]; then \
			echo "[OK]"; \
			passed=$$((passed + 1)); \
		else \
			echo "[FAIL]"; \
			echo "  Expected:"; echo "$$expected" | sed 's/^/    /'; \
			echo "  Got:"; echo "$$actual" | sed 's/^/    /'; \
			failed=$$((failed + 1)); \
		fi; \
	done; \
	echo ""; \
	echo "Positive tests: $$passed passed, $$failed failed"

test-neg: $(JAR)
	@echo "=== Running negative tests ==="
	@passed=0; failed=0; \
	for test in $(NEG_TESTS); do \
		echo -n "Testing $$test... "; \
		if $(JAVA) -jar $(JAR) $$test 2>&1 | grep -qi "error"; then \
			echo "[OK] (error detected)"; \
			passed=$$((passed + 1)); \
		else \
			echo "[FAIL] (no error)"; \
			failed=$$((failed + 1)); \
		fi; \
	done; \
	echo ""; \
	echo "Negative tests: $$passed passed, $$failed failed"

clean:
	rm -rf build target sources.txt
