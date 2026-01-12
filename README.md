# cnapp（Android 多模块工程）

本仓库是一个 Android 多模块项目（`app` + `common`/`live`/`main`/`beauty`/`im`/`mall`/`game` 等）。

## 快速开始

### 开发环境
- **JDK**：建议 **JDK 11**
- **Gradle Wrapper**：`gradle/wrapper/gradle-wrapper.properties`（本仓库使用 `gradle-7.6.4`）
- **Android Gradle Plugin (AGP)**：`build.gradle` 中 `com.android.tools.build:gradle:7.4.2`

### 打开项目
- 用 Android Studio 直接打开仓库根目录（有 `settings.gradle`）
- 若提示选择 Gradle JDK：选择 **Java 11**

## 依赖与“常见缺文件”说明

本项目存在一些 **本地 AAR/JAR** 与 **脚本文件**，如果你是从备份工程抽取出来的，可能会缺少它们：

- **Mob/ShareSDK 脚本**：根目录 `Mob.gradle`
  - `app/build.gradle` 与 `common/build.gradle` 会 `apply from: '../Mob.gradle'`
- **本地 AAR**：`MHSDK-4.2.1.aar`
  - 常见放置位置：`/libs`、`/app/libs`、`/beauty/libs`
- **本地 JAR**：`commons-io-1.4.jar`
  - 常见放置位置：`/libs`
- **签名文件**：`mixin.jks`
  - 当前 `app/build.gradle` 的 debug/release signingConfigs 默认引用 `../mixin.jks`
  - **注意**：`.gitignore` 已忽略 `*.jks`，避免误提交；建议每台机器自己放置。

## 文档入口
- 服务器连接：`docs/服务器连接说明.md`
- 开发文档（环境/模块/排错）：`docs/开发文档.md`
- 开发记录模板：`docs/开发记录.md`
- Git 版本管理：`docs/GIT版本管理.md`


