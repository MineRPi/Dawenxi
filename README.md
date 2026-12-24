# 达闻西手电筒 (Dawenxi)

> 达闻西倾情推荐！集七大“实用与奇葩并存”的手电筒模式于一体，采用玻璃拟态流光风 Material 3 UI。

## 7 大模式

- **☀ 光能**：达闻西原教旨——有光才亮，没光绝对不亮（带阈值滑块与迟滞防抖）
- **⚡ 手摇发电**：加速度计检测摇晃给虚拟电容蓄电，一停手就开始漏电并闪烁熄灭
- **🔨 老手电**：还原童年接触不良老手电，随机闪断，必须拍打手机（或点击模拟拍打）才能拍亮
- **📡 莫尔斯**：支持 `SOS` 快捷求救及自定义英文/数字，按标准国际莫尔斯时序精准闪灯发报
- **🪩 频闪灯**：1–15 Hz 可调频闪，支持夜跑警示或聚会氛围（附光敏提醒）
- **🗣 尖叫声控**：实时采集麦克风音量（仅在使用时申请录音权限），喊出声才亮，一停嘴即灭
- **🌈 柔光灯**：一键拉满屏幕亮度并支持 6 种氛围色温与全屏沉浸柔光补光

其他细节：亮灯自动保持屏幕常亮、触觉震动反馈、切后台自动停传感器/关灯并恢复屏幕亮度、Android 13+ 自动支持硬件闪光灯亮度调节。

## 代码结构

- `app/src/main/java/com/dawenxi/solarflashlight/TorchHardware.kt`：闪光灯硬件控制（含 API 33+ 亮度分级）与麦克风音量采样
- `app/src/main/java/com/dawenxi/solarflashlight/FlashlightModes.kt`：7 种模式定义与纯函数逻辑（光能迟滞、手摇蓄电、老手电接触不良、莫尔斯编码）
- `app/src/main/java/com/dawenxi/solarflashlight/MainActivity.kt`：玻璃拟态流光 UI、传感器与生命周期调度
- `app/src/test/java/com/dawenxi/solarflashlight/SolarFlashlightTest.kt`：核心模式逻辑单元测试

## 构建与运行

使用 Android Studio（Ladybug / 2024.2+）打开项目根目录即可同步并运行，或推送到 GitHub 触发 `.github/workflows/android-ci.yml` 自动测试和构建 Debug APK。
