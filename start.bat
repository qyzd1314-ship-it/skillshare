@echo off
chcp 65001 >nul
echo ========================================
echo    SkillShare 技能共享平台启动脚本
echo ========================================
echo.

REM 检查Java环境
echo [1/4] 检查 Java 环境...
java -version >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 Java 环境，请先安装 JDK 1.8+
    pause
    exit /b 1
)
echo [✓] Java 环境正常
echo.

REM 检查Maven环境
echo [2/4] 检查 Maven 环境...
mvn -version >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 Maven 环境，请先安装 Maven 3.6+
    pause
    exit /b 1
)
echo [✓] Maven 环境正常
echo.

REM 编译项目
echo [3/4] 编译项目...
cd /d "%~dp0"
cd /d "%~dp0skillshare"
mvn clean compile -q
if errorlevel 1 (
    echo [错误] 项目编译失败
    pause
    exit /b 1
)
echo [✓] 项目编译成功
echo.

REM 启动应用
echo [4/4] 启动应用...
echo 应用将在 http://localhost:8081 启动
echo API文档地址: http://localhost:8081/doc.html
echo.
echo 按 Ctrl+C 停止应用
echo ========================================
mvn spring-boot:run

pause
