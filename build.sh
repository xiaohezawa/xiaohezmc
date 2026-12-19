#!/bin/sh
# XiaohezMC 构建入口：先把 JDK 环境准备好，再调用 Gradle。
#
# 为什么需要它：
#   * Fabric Loom 1.17.21 要求 Gradle 自身运行在 Java 21+ 的 JVM 上（用 Java 17 启动会直接报错）；
#   * 而编译工具链必须是 Java 17（Minecraft 1.20.1 的编译目标）；
#   * 脚本不写死任何绝对路径，按候选列表识别本机安装位置，x64 / arm64 都适用。
#
# 用法：
#   ./build.sh                 # 等价于 ./gradlew build
#   ./build.sh clean build     # 清掉产物后重新构建
#   ./build.sh runServer       # 启动开发服务端（runClient / genSources 同理）
#
# 可用环境变量覆盖：
#   JAVA21_HOME 或 JDK21_HOME   Gradle 运行时使用的 JDK 21
#   JDK17_HOME                 编译工具链使用的 JDK 17
#   JDK_PREFIX                 JDK 安装前缀（restore-env.sh 也用它，默认 /opt/jdk）
#   GRADLE_USER_HOME           Gradle 缓存目录（默认 $HOME/.gradle）

set -e
PROJECT_DIR=$(cd "$(dirname "$0")" && pwd)

detect_jdk() {
    want="$1"; shift
    for candidate in "$@"; do
        [ -n "$candidate" ] || continue
        [ -x "$candidate/bin/java" ] || continue
        version=$("$candidate/bin/java" -version 2>&1 | head -1 | sed -E 's/.*version "([0-9]+).*/\1/')
        if [ "$version" = "$want" ]; then
            (cd "$candidate" && pwd -P)
            return 0
        fi
    done
    return 1
}

JAVA21=$(detect_jdk 21 \
    "${JAVA21_HOME:-}" "${JDK21_HOME:-}" \
    "${JDK_PREFIX:-}/current-21" \
    /opt/jdk/current-21 /opt/jdk/jdk-21* \
    /usr/lib/jvm/java-21-openjdk-* /usr/lib/jvm/temurin-21* "$HOME"/.jdks/*21* ) || {
    echo "[build.sh] 找不到 JDK 21；请先执行 ./setup-jdks.sh，或安装 JDK 21 后设置 JAVA21_HOME。" >&2
    exit 1
}

JDK17=$(detect_jdk 17 \
    "${JDK17_HOME:-}" "${JDK17:-}" \
    "${JDK_PREFIX:-}/current-17" \
    /opt/jdk/current-17 /opt/jdk/jdk-17* \
    /usr/lib/jvm/java-17-openjdk-* /usr/lib/jvm/temurin-17* "$HOME"/.jdks/*17* ) || {
    echo "[build.sh] 找不到 JDK 17；请先执行 ./setup-jdks.sh，或安装 JDK 17 后设置 JDK17_HOME。" >&2
    exit 1
}

export JAVA_HOME="$JAVA21"
export JDK17
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"

echo "[build.sh] Gradle 运行时 JDK 21 : $JAVA_HOME"
echo "[build.sh] 编译工具链  JDK 17 : $JDK17"
echo "[build.sh] GRADLE_USER_HOME  : $GRADLE_USER_HOME"

if [ "$#" -eq 0 ]; then
    set -- build
fi

# 低内存机器（例如 2GB 的云沙箱）用 gradle.properties 里的 -Xmx2G 会让 Gradle 守护进程
# 被内核 OOM 杀掉（报 "Gradle build daemon disappeared unexpectedly"）。这里按物理内存
# 自动降档；内存充足的机器不受影响，仍按 gradle.properties 的配置运行。
MEM_MB=$(awk '/^MemTotal:/{print int($2/1024)}' /proc/meminfo 2>/dev/null || echo 0)
if [ -n "$MEM_MB" ] && [ "$MEM_MB" -gt 0 ] && [ "$MEM_MB" -lt 3072 ]; then
    echo "[build.sh] 检测到内存仅 ${MEM_MB}MB，自动把 Gradle 堆降到 1G（-Xmx1024m）"
    exec "$PROJECT_DIR/gradlew" \
        "-Dorg.gradle.jvmargs=-Xmx1024m -XX:MaxMetaspaceSize=512m" \
        "--max-workers=2" "$@"
fi

exec "$PROJECT_DIR/gradlew" "$@"
