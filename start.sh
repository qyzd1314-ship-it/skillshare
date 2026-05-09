#!/bin/bash

echo "========================================"
echo "   SkillShare 技能共享平台启动脚本"
echo "========================================"
echo ""

# 检查Java环境
echo "[1/4] 检查 Java 环境..."
if ! command -v java &> /dev/null; then
    echo "[错误] 未检测到 Java 环境，请先安装 JDK 1.8+"
    exit 1
fi
echo "[✓] Java 环境正常"
echo ""

# 检查Maven环境
echo "[2/4] 检查 Maven 环境..."
if ! command -v mvn &> /dev/null; then
    echo "[错误] 未检测到 Maven 环境，请先安装 Maven 3.6+"
    exit 1
fi
echo "[✓] Maven 环境正常"
echo ""

# 编译项目
echo "[3/4] 编译项目..."
cd "$(dirname "$0")"
cd "skillshare"
mvn clean compile -q
if [ $? -ne 0 ]; then
    echo "[错误] 项目编译失败"
    exit 1
fi
echo "[✓] 项目编译成功"
echo ""

# 启动应用
echo "[4/4] 启动应用..."
echo "应用将在 http://localhost:8081 启动"
echo "API文档地址: http://localhost:8081/doc.html"
echo ""
echo "按 Ctrl+C 停止应用"
echo "========================================"
mvn spring-boot:run
