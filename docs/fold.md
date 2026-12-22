# Artemis Fold 内外屏自动切换

这是基于 [Artemis Android](https://github.com/ClassicOldSong/moonlight-android) 的实验分支。默认分支 `moonlight-noir` 保留上游源码，折叠屏功能在 `fold-auto-switch` 开发。手机端读取 Android 默认显示设备的物理尺寸，日常使用无需 ADB、Root 或后台自动化服务。

## 使用

1. 在 Fold 版中单独配对 Apollo。它使用独立包名，不会继承原版的配对和配置。
2. 在视频设置中启用「使用虚拟显示器」，确认「内外屏自动切换分辨率」已勾选。
3. 先使用不会因断开串流而关闭工作程序的桌面入口。需要实测前请保存进度。

| 识别的物理面板 | 横屏请求 | 竖屏请求 | 目标帧率 | 非计费网络码率 |
| --- | --- | --- | --- | --- |
| 内屏 2256 × 2504 | 2504 × 2256 | 2256 × 2504 | 90 FPS | 50.5 Mbps |
| 外屏 1080 × 2520 | 2412 × 1080 | 1080 × 2412 | 90 FPS | 33 Mbps |

外屏为摄像头区域预留了空间。只在本次串流中覆盖分辨率、方向、目标帧率、非计费网络码率和虚拟屏分辨率比例。手动配置与计费网络码率保留。关闭自动切换即可恢复使用手动参数。其他面板尺寸、外接显示器、非虚拟屏请求和 3D 渲染继续使用上游逻辑。

## 切屏行为

连接时按当前面板和方向选取参数。前台全屏串流期间，另一块已知面板持续出现 800 毫秒后，客户端断开旧连接，等候主机清理虚拟屏，再用原来的启动参数重新连接一次。普通旋转和刷新率变化不会触发重连。若系统在合盖时锁屏、暂停应用或禁止外屏接续，可能需要解锁后手动重开。

**请核对 Apollo 的断开策略。** 客户端不发送退出应用命令，但主机可能配置为最后一台设备断开即终止应用。重连期间会短暂黑屏，主机的实体屏也可能暂时亮起。使用前请关闭会导致未保存游戏进度丢失的主机选项，或仅在桌面会话中测试。实际中断时长和实体屏恢复效果需要真机验证。

## 构建与检查

使用 JDK 17、Android SDK 36、Build Tools 35.0.0 和 NDK 27.0.12077973。Windows 建议放在不含空格和非 ASCII 字符的短路径下。首次构建需要能访问 Gradle、Google Maven、Maven Central 和 JitPack。

```powershell
git clone --branch fold-auto-switch --recurse-submodules https://github.com/zhoupengjie/Artemis-Fold.git
Set-Location Artemis-Fold
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest --tests "com.limelight.Fold*"
.\gradlew.bat :app:assembleNonRoot_gameDebug "-Pandroid.injected.build.abi=arm64-v8a"
```

调试包名为 `com.limelight.artemisfold.debug`，发布包名为 `com.limelight.artemisfold`。调试构建用于本地验证，正式分发需要独立签名。请勿提交密钥、配对信息或个人日志。

## 真机验收清单

- 分别从内外屏横竖两个方向新建串流，比较手机解码尺寸、Apollo 请求尺寸与实际捕获尺寸。
- 展开再合上，验证每次稳定切屏只重连一次。确认旧虚拟屏释放，输入和声音恢复。
- 短时反复折叠、变更刷新率、锁屏、进入画中画和手动断开时，确认没有意外重连。
- 关闭自动切换，确认手动分辨率生效。最后断开并核对原来的实体显示器布局。
