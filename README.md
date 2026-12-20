# Echoes of the Old World / 旧界残响

NeoForge 1.21.1 / Java 21 初版工程。

## v0.1 内容

- `relict:old_photograph` / 旧照片
- `relict:old_album` / 旧相册
- 用旧照片右键旧相册，在相册上方两格空位开启入口。走进传送门后按相同 x/z 坐标附近的安全落点进入旧世界；入口是单向的，照片不消耗。
- 旧世界维度：0~127，128 高度
- 基础旧版地层：旧草方块、旧泥土、旧石头
- 基础旧版矿石：煤、铁、金、红石、青金石、钻石

## 运行与构建

先安装 JDK 21，令 `JAVA_HOME` 指向它。在仓库根目录执行：

| 用途 | Windows (PowerShell) | Linux / macOS |
| --- | --- | --- |
| 编译 | `.\gradlew.bat compileJava` | `./gradlew compileJava` |
| 构建 JAR | `.\gradlew.bat build` | `./gradlew build` |
| 启动开发客户端 | `.\gradlew.bat runClient` | `./gradlew runClient` |

如果需要指定本机特有的 JDK 路径，请配置 `JAVA_HOME` 或用户目录下的
`~/.gradle/gradle.properties`，不要把机器路径写进仓库。

## 注意

项目使用 NeoForge 1.21.1 和 Java 21。贴图、模型、音效及其动画配置均保存在 `src/main/resources/assets/relict` 中，结构模板与生成配置保存在 `src/main/resources/data/relict` 中。普通 `jar`、`build`、`runClient` 和 `exportLocalJar` 均使用这套资源。

`preparePrimHistoricalPack` 与 `prepareDevTutorialRuins` 用于历史资源考据和独立预览。克隆仓库后可直接使用 Gradle wrapper 构建或启动开发客户端。构建后可使用 `python tools/validate_relict_release.py --jar build/libs/relict-0.30.2.jar` 核对源码与 JAR 内的资源，文件名中的版本号以 `gradle.properties` 为准。
