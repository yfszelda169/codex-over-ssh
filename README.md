# Codex over SSH

**把远端 Codex 带到手机。**

手机负责查看、输入、文件和审批；代码、账号、工具调用与任务执行始终留在你自己的电脑上。

[中文](README.md) | [English](README.en.md)

> 当前版本：`0.5.8`

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![GitHub release](https://img.shields.io/github/v/release/yfszelda169/codex-andriod-over-ssh)](https://github.com/yfszelda169/codex-andriod-over-ssh/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> 当前源码版本：`0.5.1`
>
> 仓库：[yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)
>
> 基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改。

![手机端会话界面](docs/images/04-workspace-chat.png)

## 它是什么

Codex over SSH 是一个 Android 远程客户端。它通过 SSH 连接电脑上的 Codex CLI，并使用官方 `codex app-server` 协议读取会话、发送消息和处理审批。

```text
Android App
    │ SSH
    ▼
codex app-server ── 普通 stdio 模式
    │
    └── codex app-server proxy ── 官方 daemon（可选）
```

- 手机不运行 Agent，也不需要安装 Node.js 或 Codex。
- 图片和文件通过 SSH/SFTP 传输。
- 凭据使用 Android Keystore 加密，不经过第三方云端。
- 支持手机和 600dp 以上平板布局。

## 截图

| 首次使用 | 连接主机 | 流量设置 |
| --- | --- | --- |
| <img src="docs/images/01-onboarding-welcome.png" width="240" alt="首次使用"> | <img src="docs/images/02-onboarding-connection.png" width="240" alt="连接主机"> | <img src="docs/images/03-onboarding-preferences.png" width="240" alt="流量设置"> |

| 会话 | 项目抽屉 | 设置 |
| --- | --- | --- |
| <img src="docs/images/04-workspace-chat.png" width="240" alt="会话"> | <img src="docs/images/05-workspace-drawer.png" width="240" alt="项目抽屉"> | <img src="docs/images/06-settings.png" width="240" alt="设置"> |

## 快速开始

> [!IMPORTANT]
> **使用前先配置好手机到 Codex SSH 主机的网络路径。**
>
> - 手机和主机在同一局域网时，可以直接连接。
> - 不在同一局域网时，必须先配置内网穿透；如果 Codex SSH 主机已经配置好 Tailscale，可以直接使用现有 Tailscale。
> - 自建穿透建议优先使用 **Headscale 部署本地 Tailscale 控制面**，或使用**本地 WireGuard 服务**。不建议依赖不可控的第三方公网穿透。
> - 如果在中国境内使用 WireGuard，Codex SSH 主机也必须部署在中国境内；不要把主机放在境外。
> - 不要把 SSH 的 22 端口直接暴露到公网。

### 1. 准备电脑

电脑需要：

- macOS 或 Linux（推荐），或可用的 Windows OpenSSH 环境。
- OpenSSH Server，支持密码或 PEM/OpenSSH 私钥登录。
- 已启用 SFTP。
- 已安装并登录 Codex CLI。
- 手机可以访问该主机；同一局域网、Tailscale、WireGuard 或端口转发均可。

在电脑的登录终端中确认：

```bash
codex --version
codex app-server proxy --help
```

### 2. 安装 App

从 [GitHub Releases](https://github.com/yfszelda169/codex-andriod-over-ssh/releases) 下载 APK。Releases 可能暂时落后于主分支，最新源码版本以 `app/build.gradle.kts` 为准。

也可以直接从源码构建：

```bash
./gradlew assembleDebug
```

### 3. 连接远程主机

在 App 中填写：

- 主机地址和 SSH 端口
- 用户名
- 密码，或 OpenSSH/PEM 私钥及可选口令

首次连接会显示 SSH 主机指纹。确认 SHA-256 指纹后，App 才会发送认证信息。连接成功后，远端项目和会话会自动导入。

## 断线续跑

普通 stdio 模式下，SSH 断开时对应 app-server 进程会结束，运行中的任务也可能中断。

如果电脑上启用了官方 app-server daemon，手机锁屏、断网或 SSH 断开后，任务仍会在电脑上继续。App 会自动通过 `codex app-server proxy` 重连，不需要 `nc` 或额外 bridge。

启用 daemon 时，App 进入后台 15 秒后会释放当前会话订阅，但不会中断远端任务。回到前台或在另一台设备打开同一会话时，App 会重新 `thread/resume` 并同步运行状态，用于 Pad 和手机之间的交接。

macOS/Linux 上启用：

```bash
codex app-server daemon bootstrap
codex app-server daemon version
```

检查控制 socket：

```bash
test -S "$HOME/.codex/app-server-control/app-server-control.sock" && echo ready
```

说明：

- `bootstrap` 当前启动的是 detached 托管进程，不等同于 macOS LaunchAgent 或 systemd 开机自启。
- 如果希望重启电脑后仍自动运行，需要额外配置登录启动项，或在每次登录后执行 `codex app-server daemon start`。
- 目前断线续跑主要验证 macOS/Linux；Windows 可以使用基础连接，但 daemon 自动识别不是主要支持路径。

## 主要功能

- 会话、项目、归档、置顶、重命名、Fork 和上下文压缩
- 流式输出、运行中转向、Plan 实施卡片、Goals、停止与审批
- 模型、推理强度、服务等级和权限配置
- `@` 远端文件模糊搜索、图片输入与消息回显、文件上传和下载
- 图片/音频/视频预览，以及 Android 文本、图片、文件分享
- 交互式终端、MCP 状态与 OAuth、Skills 启停、插件安装管理
- Changes、逐文件 diff、行内评论、暂存、提交、撤销和基线分支审查
- 任务完成/审批通知，点击直达对应会话
- 多会话并行：前台任务继续操作，最多保留 3 个后台任务；侧栏显示运行中、待审批、已完成、失败和未读状态，完成或等待审批时发送通知
- 应用内提示条可点击任意空白区域关闭；锁屏或长时间后台恢复后会自动重载并滚动到最新消息
- 运行中追加消息会自动等待 turn id 同步后发送；同步超时或发送失败的内容会同步落盘，App 重启或升级后仍可恢复
- 同一会话在 Pad、手机或桌面端被更新时，当前打开的 SSH 会话会收到远端状态变化，并以前台增量同步作为兜底自动刷新时间线
- 今日 Token 收发统计、跨重启保留
- 主题、字号、流量节省、SSH keepalive
- 手机抽屉布局、平板常驻侧栏和双列设置页

更多功能对照见 [DESKTOP_PARITY.zh.md](docs/DESKTOP_PARITY.zh.md)。

## 安全设计

- 密码、私钥和口令使用 Android Keystore 中的 AES-GCM 密钥加密。
- Android 备份和设备迁移不包含 App 数据。
- SSH 主机指纹首次显式确认；主机密钥变化后连接会被阻止。
- App 不提供云中转，不把代码或凭据发送到第三方服务。
- 默认远程权限为 `workspace-write` + `on-request`；完全访问需要用户明确开启。

请使用专用、权限尽量小的远程账号，并优先通过 Tailscale、WireGuard 或内网访问 SSH，不建议直接把 22 端口暴露到公网。

## 系统要求

### 手机

- Android 8.0（API 26）及以上
- 2GB 内存可运行，4GB 更舒适
- 建议预留 300–500MB 用于缓存、图片和文件

### 电脑

- **首选：16GB 内存或以上的 Mac mini**，并保持 **24 小时开机、不休眠**
- 其他 Mac/Linux 电脑建议达到同等内存、SSD 和稳定网络配置
- 普通项目至少预留 10GB 可用空间
- 项目包含大型编译、模拟器或机器学习任务时，按项目本身要求配置
- 电脑需保持网络在线；建议使用固定电源并关闭自动睡眠

### 兼容性

当前重点验证基线为 Codex CLI `0.164.0`。其他版本通常可以连接，但 Codex 跨大版本升级后应先做协议回归测试。

## 常见问题

| 现象 | 处理 |
| --- | --- |
| `codex: command not found` | 确认 Codex 安装在 SSH 登录 shell 的 `PATH` 中 |
| 提示主机指纹变化 | 先核对电脑的 SSH 主机公钥，不要直接忽略 |
| 无法上传/预览远端文件 | 确认 SSH 服务启用了 SFTP subsystem |
| 提示会话正在被其他客户端占用 | 关闭 Desktop 或其他客户端中的同一会话后重试 |
| 不能断线续跑 | 检查官方 daemon socket，并确认 `codex app-server proxy --help` 可用 |
| 电脑重启后 daemon 不在 | 重新执行 `codex app-server daemon start`，或配置登录自启 |

## 从源码构建

要求：

- JDK 17
- Android SDK 35

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
cd codex-andriod-over-ssh
./gradlew assembleDebug
```

运行 Android 设备回归测试：

```bash
./gradlew connectedDebugAndroidTest
```

构建签名 release 前设置：

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

签名材料和 APK 不要提交到仓库。

## 文档

- [架构与协议边界](docs/ARCHITECTURE.md)
- [桌面功能对照](docs/DESKTOP_PARITY.zh.md)
- [平板布局规范](docs/PAD_LAYOUT.zh.md)
- [资源与首启优化计划](docs/RESOURCE_AND_FIRST_RUN_PLAN.md)

## 致谢

本项目基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改而来。

也感谢 [OpenAI Codex](https://github.com/openai/codex) 提供的 app-server 协议和开源实现。

- 原项目：Copyright 2026 Hao Liu，Apache License 2.0
- OpenAI Codex：Copyright 2025 OpenAI，Apache License 2.0
- 本分支修改：Copyright 2026 yfszelda169

本项目是非官方社区客户端，与 OpenAI 没有隶属关系，也未获得其背书。Codex 和 OpenAI 是各自权利人的商标。

## 许可证

[Apache License 2.0](LICENSE)。版权与归属信息见 [NOTICE](NOTICE)。
