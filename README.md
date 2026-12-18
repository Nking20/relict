# Echoes of the Old World / 旧界残响

NeoForge 1.21.1 / Java 21 初版工程。

## v0.1 内容

- `relict:old_photograph` / 旧照片
- `relict:old_album` / 旧相册
- 用旧照片右键旧相册，在相册上方两格空位开启入口。走进传送门后按相同 x/z 坐标附近的安全落点进入旧世界；入口是单向的，照片不消耗。
- 旧世界维度：0~127，128 高度
- 基础旧版地层：旧草方块、旧泥土、旧石头
- 基础旧版矿石：煤、铁、金、红石、青金石、钻石

## 运行命令

```bat
cd C:\Users\潘迈杰\Desktop\relict
E:\temurin-21\bin\java.exe -classpath gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain runClient
```

## 构建命令

```bat
cd C:\Users\潘迈杰\Desktop\relict
E:\temurin-21\bin\java.exe -classpath gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain build
```

## 注意

项目使用 NeoForge 1.21.1 和 Java 21。当前完整贴图、模型、音效及其动画配置均保存在 `src/main/resources/assets/relict` 中，普通 `jar`、`build`、`runClient` 及 `exportLocalJar` 均使用这套资源。

`preparePrimHistoricalPack` 用于历史资源考据和重新提取。克隆仓库后可直接使用 Gradle wrapper 构建或启动开发客户端。
