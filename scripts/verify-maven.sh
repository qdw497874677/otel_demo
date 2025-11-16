#!/bin/bash

echo "=== Maven Build Verification Script ==="

# Check if Maven is available
if ! command -v mvn &> /dev/null; then
    echo "❌ Maven is not installed or not in PATH"
    echo "Please install Maven to run build verification"
    exit 1
fi

echo "✅ Maven found: $(mvn --version | head -1)"

# Check Java version
if ! command -v java &> /dev/null; then
    echo "❌ Java is not installed or not in PATH"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -1 | cut -d'"' -f2 | cut -d'.' -f1)
echo "✅ Java found: $JAVA_VERSION"

if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "❌ Java 17 or higher is required"
    exit 1
fi

echo "✅ Java version check passed"

# Check project structure
echo "=== Checking Project Structure ==="

if [ ! -f "pom.xml" ]; then
    echo "❌ Root pom.xml not found"
    exit 1
fi
echo "✅ Root pom.xml found"

# Check module directories
MODULES=("llm-service" "otel-collector" "otel-storage")
for module in "${MODULES[@]}"; do
    if [ ! -d "$module" ]; then
        echo "❌ Module directory not found: $module"
        exit 1
    fi

    if [ ! -f "$module/pom.xml" ]; then
        echo "❌ Module pom.xml not found: $module/pom.xml"
        exit 1
    fi

    if [ ! -d "$module/src/main/java" ]; then
        echo "❌ Source directory not found: $module/src/main/java"
        exit 1
    fi

    echo "✅ Module structure verified: $module"
done

# Check for common syntax errors
echo "=== Checking for Common Syntax Errors ==="

# Check for the 'as' keyword issue (Kotlin style alias in Java)
echo "Checking for import alias issues..."
if grep -r " as " --include="*.java" .; then
    echo "❌ Found 'as' keyword usage - this is invalid Java syntax"
    echo "Please fix import statements to use proper Java syntax"
    exit 1
else
    echo "✅ No import alias issues found"
fi

# Check for missing imports or common issues
echo "Checking for basic syntax validation..."

# Try to run Maven validation
echo "=== Running Maven Validation ==="

if mvn validate -q; then
    echo "✅ Maven validation passed"
else
    echo "❌ Maven validation failed"
    echo "There are issues with the Maven configuration"
    exit 1
fi

# Try to compile without running tests
echo "=== Running Maven Compilation (dry run) ==="

if mvn compile -DskipTests -Dmaven.test.skip=true -q; then
    echo "✅ Maven compilation successful"
else
    echo "❌ Maven compilation failed"
    echo "There are compilation errors in the code"
    exit 1
fi

echo "=== All Checks Passed! ==="
echo "✅ Maven build configuration is correct"
echo "✅ Project can be compiled successfully"
echo ""
echo "Next steps:"
echo "1. Run 'mvn clean package' to build the project"
echo "2. Run 'mvn test' to execute tests"
echo "3. Run 'docker-compose up -d' to start the services"