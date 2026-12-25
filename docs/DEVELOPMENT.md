# 开发环境记录

## 已准备

- 工程目录 `J:\IEAEAssembler`
- Forge 1.12.2 MDK 基础文件
- Forge `14.23.5.2860` 本地依赖
- Immersive Engineering `0.12-98` 本地依赖
- Applied Energistics 2 `rv6-stable-7` 本地依赖
- Java 8 源码/字节码目标
- mod id `ieaeassembler`
- 初始 AE2 rv6 编码样板适配类

## 本机工具链状态

当前工程使用 Zulu Java 8 JDK `8.98.0.201`。Forge 1.12.2、ForgeGradle 3 和 Gradle 4.9 都通过 `gradle.properties` 固定到这个 JDK，不能使用 Java 17 作为本工程的 Gradle JVM。

## 首次执行

```powershell
Set-Location J:\IEAEAssembler
$env:JAVA_HOME = 'C:\Users\十一月\.jdks\zulu8.98.0.201-ca-jdk8'
 $env:Path = "$env:JAVA_HOME\bin;$env:Path"
\.\gradlew.bat tasks
\.\gradlew.bat eclipse
\.\gradlew.bat build
```

如果需要 IDEA 工程，可以把第二条换成 `\.\gradlew.bat idea`。

## 依赖约定

`libs/` 下的 jar 只用于本地开发和编译，不进入 Git，也不由本模组重新分发。运行整合包时使用玩家已有的 IE 与 AE2 版本。以后更换 IE 或 AE2 构建，必须同步更新 `libs/` 并执行兼容性测试。
