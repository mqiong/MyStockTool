@echo off
echo ========================================
echo   MyStockTool Build Script
echo ========================================
echo.

set "JDK25=C:\Users\25140\.jdks\openjdk-25.0.2"

echo [1/3] Building project...
set "JAVA_HOME=%JDK25%"
"%JDK25%\bin\java" -version
echo.

call mvn clean package -DskipTests
if errorlevel 1 (
    echo Build failed!
    pause
    exit /b 1
)
echo Build OK!
echo.

echo [2/3] Checking Fat JAR...
if not exist "target\MyStockTool-1.0-SNAPSHOT-jar-with-dependencies.jar" (
    echo ERROR: Fat JAR not found
    pause
    exit /b 1
)
echo Fat JAR OK!
echo.

echo [3/3] Creating application image with jpackage...
echo.

if exist "output\MyStockTool" rmdir /s /q "output\MyStockTool"

"%JDK25%\bin\jpackage.exe" ^
    --input target ^
    --name MyStockTool ^
    --main-jar MyStockTool-1.0-SNAPSHOT-jar-with-dependencies.jar ^
    --main-class com.stocktool.ui.Launcher ^
    --type app-image ^
    --dest output ^
    --java-options "-Dfile.encoding=UTF-8" ^
    --java-options "-Xms256m" ^
    --java-options "-Xmx512m" ^
    --app-version 1.0.0 ^
    --vendor "MyStockTool" ^
    --win-console

if errorlevel 1 (
    echo.
    echo jpackage failed!
    pause
    exit /b 1
)

echo.
echo ========================================
echo   Build Success!
echo ========================================
echo.
echo Output folder: output\MyStockTool\
echo Run: output\MyStockTool\MyStockTool.exe
echo.
echo Note: This is a portable application folder.
echo       Copy the entire MyStockTool folder to any location.
echo.
pause
