# Codex over SSH

**把电脑上的 Codex 工作区带到手机。**

手机负责查看、输入、文件和审批；代码、账号、工具调用与任务执行始终留在你自己的电脑上。

[**中文**](README.md) | [English](README.en.md)

> 当前版本：`0.5.12`
>
> [隐私政策](PRIVACY.md)

[![Android CI](https://github.com/yfszelda169/codex-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-over-ssh/actions/workflows/android.yml)
[![GitHub release](https://img.shields.io/github/v/release/yfszelda169/codex-over-ssh)](https://github.com/yfszelda169/codex-over-ssh/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

## 它是什么

Codex over SSH 是一个 Android 远程客户端。它通过 SSH 连接你自己的 Codex 主机，并使用官方 `codex app-server` 协议加载项目与会话、发送消息、查看流式输出并处理审批。

| 适合 | 不适合 |
| --- | --- |
| 已经在 Mac、Linux 或 Windows 主机上使用 Codex CLI | 想让 Codex 或 Agent 完全在手机本地运行 |
| 想随时用手机查看进度、回复消息和处理审批 | 没有一台可访问的 Codex 主机 |
| 能用局域网、Tailscale 或 WireGuard 访问主机 | 不能使用 SSH 或私有网络 |

- 手机不运行 Agent，也不需要安装 Node.js、Codex 或项目依赖。
- 项目和会话从远端 Codex 历史自动导入，并按工作目录归类。
- SSH 凭据由 Android Keystore 加密，不经过第三方云中转。
- 手机通过抽屉打开会话列表；设置页集中管理连接、语言、主题和流量选项。

## 快速开始

> **重要提示**
>
> **先确认手机能访问 Codex SSH 主机。**
>
> - 同一局域网可以直接连接。
> - 跨网络时先配置 Tailscale、Headscale 或 WireGuard。
> - 如果在中国境内使用 WireGuard，Codex SSH 主机也必须部署在中国境内。
> - 不要把 SSH 的 22 端口直接暴露到公网。

### 1. 一键部署主机（推荐）

Windows 或 macOS 用户可以使用 **Codex Remote Helper** 一键部署手机所需的主机环境：

- 打开 [Codex Remote Helper](https://github.com/yfszelda169/codex-remote-helper)，下载并运行对应平台版本。
- 点击“一键准备”。
- Helper 会检查并按需安装 Codex、开启 SSH 与 SFTP、启动官方 `app-server` daemon，并显示连接地址、端口、用户名和主机指纹。
- 需要密钥时点击“生成手机密钥”，把下载目录中的 `.key` 文件传到手机，在 App 中选择“从密钥文件读取”。

Helper 的本机控制台只监听 `127.0.0.1`，不会通过网络发送私钥。没有桌面环境或不想使用 Helper 时，继续按下面的手动步骤配置。

### 2. 主机要求

- macOS 或 Linux（推荐），或可用的 Windows OpenSSH 环境。
- OpenSSH Server，支持密码或 PEM/OpenSSH 私钥登录。
- SFTP 已启用。
- Codex CLI 已安装并登录。
- 手机可以访问该主机：局域网、Tailscale、WireGuard 或端口转发均可。

在主机的登录终端中确认：

```bash
codex --version
codex app-server proxy --help
```

### 3. 安装 App

从 [GitHub Releases](https://github.com/yfszelda169/codex-over-ssh/releases) 下载最新 APK。平板专用版见 [Codex over SSH Pad](https://github.com/yfszelda169/codex-over-ssh-pad)。

Android 8.0 及以上可以直接安装。安装时，系统可能会要求允许浏览器或文件管理器安装应用。

### 4. 连接并完成第一次操作

在 App 中填写主机地址、SSH 端口、用户名，以及密码或 OpenSSH/PEM 私钥。

首次连接会显示 SSH 主机的 SHA-256 指纹。确认指纹后，App 才会发送认证信息。

连接成功后，远端项目和会话会出现在侧栏或抽屉中。打开一条会话，输入消息并发送；Codex 的输出会流式显示，需要确认的操作会直接出现在会话里。

## 工作方式

```mermaid
flowchart LR
  A[Android App<br/>查看、输入、审批] -->|SSH + SFTP| B[你的 Codex 主机]
  B --> C[codex app-server<br/>默认 stdio]
  B -.-> D[codex app-server proxy]
  D --> E[官方 app-server daemon]
  C --> F[项目、Codex 登录、工具与审批]
  E --> F
```

普通连接会在远端启动 `codex app-server --listen stdio://`。如果主机已经运行官方 daemon，App 会通过 `codex app-server proxy` 和 WebSocket 控制通道重连，使手机断线后任务仍可在电脑上继续。App 不会安装额外 daemon、bridge 或 `nc`。

## 主要功能

- 浏览项目与会话，支持归档、置顶、重命名、Fork 和上下文压缩。
- 流式输出、运行中追加消息、Plan、Goals、停止和完整审批。
- 模型、推理强度、服务等级、权限配置，以及远端 Codex 回复语言。
- `@` 远端文件模糊搜索、图片输入、文件上传和下载。
- 图片、音频和视频预览，以及从其他 Android 应用分享文本、图片和文件。
- 交互式终端、MCP 状态与 OAuth、Skills 启停、插件浏览和安装。
- Changes 页面、逐文件 diff、行内评论、暂存、提交、撤销和基线分支审查。
- 任务完成与审批通知、今日 Token 统计、主题、字号、流量节省和 SSH keepalive。
- 多会话并行：前台任务继续操作，最多保留 3 个后台任务；侧栏显示运行中、待审批、已完成、失败和未读状态。
- 应用内提示条可点击任意空白区域关闭；锁屏或长时间后台恢复后自动重载并滚动到最新消息。
- 运行中追加消息会自动等待 turn id 同步后发送；同步超时或发送失败的内容会落盘保存，App 重启或升级后仍可恢复。
- 同一会话在 Pad、手机或桌面端被更新时，当前会话会处理远端状态变化，并以每 4 秒的前台增量同步兜底刷新时间线。
- 设置 → 关于 → 检查更新：从 GitHub Releases 检查新版本，下载并校验包名、版本号与签名后交给系统覆盖安装。
- 手机抽屉式会话导航，以及字号、主题、语言、流量节省和 SSH keepalive 设置。

## 界面截图

| 首次设置 | 项目与会话 | 设置与语言 |
| --- | --- | --- |
| <img src="docs/images/01-onboarding-welcome.png" width="240" alt="首次设置"> | <img src="docs/images/05-workspace-drawer.png" width="240" alt="项目与会话"> | <img src="docs/images/06-settings.png" width="240" alt="设置与语言"> |

## 多语言与远端语言

界面支持简体中文、繁体中文、英语、法语、俄语、德语、西班牙语和日语。

首次启动会跟随系统语言；无法识别的系统语言回退英语。设置 → 本地设置 → 语言可以随时切换，并在重启后保留。

设置 → 远端设置 → 回复语言会写入远端 Codex 的全局 `instructions`。原有指令会保留，修改只影响新会话。

## 断线续跑

普通 stdio 模式下，SSH 断开时对应的 app-server 进程会结束，运行中的任务可能中断。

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
- 断线续跑主要验证 macOS/Linux；Windows 可以使用基础 SSH 连接，但 daemon 自动识别不是主要支持路径。

## 安全、隐私与权限

- 密码、私钥和口令使用 Android Keystore 中的 AES-GCM 密钥加密。
- Android 备份和设备迁移不包含 App 数据。
- SSH 主机指纹首次显式确认；主机密钥变化后连接会被阻止。
- App 不提供云中转，不把代码或凭据发送到第三方服务。
- 默认远程权限为 `workspace-write` + `on-request`；完全访问需要用户明确开启。
- App 申请网络、网络状态、通知、前台数据同步和唤醒锁权限；仅在你主动安装 GitHub 更新时请求“安装未知应用”权限。不申请广泛存储权限。

请使用专用、权限尽量小的远程账号，并优先通过 Tailscale、WireGuard 或内网访问 SSH。

## 系统要求

### 手机

- Android 8.0（API 26）及以上。
- 2GB 内存可以运行，4GB 更舒适。
- 建议预留 300–500MB 用于缓存、图片和文件。

### 主机

- 首选 16GB 内存或以上的 Mac mini，并保持 24 小时开机、不休眠。
- 其他 Mac/Linux 主机建议达到同等内存、SSD 和稳定网络配置。
- 普通项目至少预留 10GB 可用空间；大型编译、模拟器或机器学习任务按项目要求配置。
- 建议使用固定电源并关闭自动睡眠。

当前重点验证基线为 Codex CLI `0.164.0`。其他版本通常可以连接，但 Codex 跨大版本升级后应先做协议回归测试。

## 常见问题

| 现象 | 处理 |
| --- | --- |
| `codex: command not found` | 确认 Codex 安装在 SSH 登录 shell 的 `PATH` 中 |
| 提示主机指纹变化 | 先核对主机的 SSH 公钥，不要直接忽略 |
| 无法上传或预览远端文件 | 确认 SSH 服务启用了 SFTP subsystem |
| 提示会话正在被其他客户端占用 | 关闭 Desktop 或其他客户端中的同一会话后重试 |
| 不能断线续跑 | 检查官方 daemon socket，并确认 `codex app-server proxy --help` 可用 |
| 主机重启后 daemon 不在 | 重新执行 `codex app-server daemon start`，或配置登录自启 |

## 文档

- [使用与部署 Wiki](https://github.com/yfszelda169/codex-over-ssh/wiki)
- [架构与协议边界](docs/ARCHITECTURE.md)
- [桌面功能对照](docs/DESKTOP_PARITY.zh.md)
- [Desktop parity matrix](docs/FEATURE_PARITY.md)
- [资源与首启优化计划](docs/RESOURCE_AND_FIRST_RUN_PLAN.md)

## 反馈

遇到问题请提交 [GitHub Issue](https://github.com/yfszelda169/codex-over-ssh/issues)。

提交前请先移除密码、私钥、主机指纹、个人路径和其他敏感信息，并附上：

- App 版本、Android 版本和手机型号
- 主机系统与远端 Codex 版本
- 可复现步骤、实际结果和错误提示

## 致谢

本项目基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改而来。

也感谢 [OpenAI Codex](https://github.com/openai/codex) 提供的 app-server 协议和开源实现。

- 原项目：Copyright 2026 Hao Liu，Apache License 2.0
- OpenAI Codex：Copyright 2025 OpenAI，Apache License 2.0
- 本分支修改：Copyright 2026 yfszelda169

本项目是非官方社区客户端，与 OpenAI 没有隶属关系，也未获得其背书。Codex 和 OpenAI 是各自权利人的商标。

## 许可证

[Apache License 2.0](LICENSE)。版权与归属信息见 [NOTICE](NOTICE)。
