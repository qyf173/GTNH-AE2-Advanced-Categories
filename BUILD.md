# Build

## 环境

- Java 8 toolchain（这是编译目标；游戏运行 JVM 可以是更高版本）
- Gradle 9.9.0（本地构建工具）
- RFG 2.0.6
- GTNH 2.9.1 Minecraft 1.7.10 依赖

## 依赖文件

GitHub 源码树不提交第三方 JAR。首次构建前，将开发期依赖放到本地 `libs/` 目录：

- `appliedenergistics2-rv3-beta-1104-GTNH.jar`
- `NotEnoughItems-2.8.175-GTNH.jar`
- `gtnhlib-0.11.58.jar`
- `fastutil-8.5.12.jar`
- `gson-2.2.4.jar`

依赖来源及许可证见 `THIRD-PARTY-NOTICES.md`。这些 JAR **不进入玩家发布包**，也不属于本项目的 LGPL-3.0-only 授权内容；请按上游许可证使用。

## 构建命令

```bash
./gradlew clean build --offline --no-daemon
```

Linux/macOS 使用 `./gradlew`，Windows 使用 `gradlew.bat`；没有 Wrapper 时可使用与项目兼容的外部 Gradle。

指定 JDK 路径示例（本机工具目录按实际情况替换）：

```bash
./gradlew clean build --offline --no-daemon \
  -Dorg.gradle.java.installations.paths=<jdk8>,<jdk17+>
```

## 自动测试任务

```bash
./gradlew cat06IconTest
./gradlew cat07SchemeTest
./gradlew cat05PerformanceTest
```

当前版本不内置预设；分类方案由用户放在 `config/aecategories/schemes/` 中导入。

## 版本

- `@Mod.version`: `1.1.3`
- Archives name: `GTNH-AE2-Advanced-Categories`
- 产物：`build/libs/GTNH-AE2-Advanced-Categories-1.1.3.jar`
