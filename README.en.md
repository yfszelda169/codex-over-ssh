# Codex over SSH

**Bring your remote Codex workspace to your phone.**

The phone is the viewer, composer, file picker, and approval surface. Code, credentials, tools, and task execution stay on your own computer.

[中文](README.md) | **English**

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![GitHub release](https://img.shields.io/github/v/release/yfszelda169/codex-andriod-over-ssh)](https://github.com/yfszelda169/codex-andriod-over-ssh/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> Current source version: `0.5.8`
>
> Repository: [yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)
>
> Based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android).

![Phone conversation](docs/images/04-workspace-chat.png)

## What it is

Codex over SSH is an Android remote client for the Codex CLI. It connects to the Codex host over SSH and speaks the official `codex app-server` protocol to load conversations, send messages, and handle approvals.

```text
Android App
    │ SSH
    ▼
codex app-server ── stdio mode
    │
    └── codex app-server proxy ── official daemon (optional)
```

- No local agent or local Codex installation is required on Android.
- Credentials are encrypted with Android Keystore.
- Images and files travel over the existing SSH/SFTP connection.
- Phones use a drawer layout; tablets get a permanent sidebar and wider settings pages.

## Screenshots

| First run | Connect host | Data saver |
| --- | --- | --- |
| <img src="docs/images/01-onboarding-welcome.png" width="240" alt="First run"> | <img src="docs/images/02-onboarding-connection.png" width="240" alt="Connect host"> | <img src="docs/images/03-onboarding-preferences.png" width="240" alt="Data saver"> |

| Conversation | Project drawer | Settings |
| --- | --- | --- |
| <img src="docs/images/04-workspace-chat.png" width="240" alt="Conversation"> | <img src="docs/images/05-workspace-drawer.png" width="240" alt="Project drawer"> | <img src="docs/images/06-settings.png" width="240" alt="Settings"> |

## Quick start

> [!IMPORTANT]
> **Configure the network path from the phone to the Codex SSH host before first use.**
>
> - A direct connection is fine when the phone and host are on the same LAN.
> - Otherwise, configure private networking first. If the Codex SSH host already has Tailscale configured, use that existing Tailscale path.
> - For self-hosted access, prefer **Headscale as a local Tailscale control plane** or a **local WireGuard service**. Avoid relying on an uncontrolled third-party tunnel.
> - If WireGuard is used in mainland China, the Codex SSH host must also be in mainland China. Do not place the host overseas.
> - Do not expose SSH port 22 directly to the public internet.

### 1. Prepare the computer

The host needs:

- macOS or Linux (recommended), or a working Windows OpenSSH setup.
- OpenSSH Server with password or PEM/OpenSSH private-key authentication.
- SFTP enabled.
- Codex CLI installed and signed in.
- A network path from the phone, such as the local LAN, Tailscale, WireGuard, or port forwarding.

Check the host from its login shell:

```bash
codex --version
codex app-server proxy --help
```

### 2. Install the app

Download an APK from [GitHub Releases](https://github.com/yfszelda169/codex-andriod-over-ssh/releases). A release may lag behind the main branch; `app/build.gradle.kts` is authoritative for the source version.

Build from source if needed:

```bash
./gradlew assembleDebug
```

### 3. Connect the host

Enter the host, SSH port, username, and either a password or an OpenSSH/PEM private key.

On the first connection, the app displays the host's SHA-256 fingerprint. Credentials are sent only after you explicitly confirm it. Projects and conversations are then imported from the remote Codex history.

## Continue after disconnect

In ordinary stdio mode, the app-server process ends when SSH disconnects, so a running task may be interrupted.

With the official app-server daemon, a task can continue while the phone is locked or offline. The app reconnects through `codex app-server proxy` without `nc` or another bridge.

With the daemon enabled, the app releases its current thread subscription 15 seconds after entering the background without interrupting the remote task. Returning to the foreground, or opening the same conversation on another device, resumes the thread and synchronizes its live state for Pad-to-phone handoff.

Enable it on macOS/Linux:

```bash
codex app-server daemon bootstrap
codex app-server daemon version
```

Check the control socket:

```bash
test -S "$HOME/.codex/app-server-control/app-server-control.sock" && echo ready
```

Notes:

- In Codex 0.164, `bootstrap` starts a detached managed process. It is not the same as a macOS LaunchAgent or a systemd boot service.
- To start it automatically after a reboot, add a login item or run `codex app-server daemon start` after signing in.
- Continuation is primarily tested on macOS/Linux. Windows can use the basic SSH path, but automatic daemon detection is not the main supported path.

## Features

- Conversations, projects, archive, pin, rename, fork, and context compaction
- Streaming, steering, Plan implementation cards, Goals, stop, and approvals
- Models, reasoning effort, service tiers, and permission profiles
- Remote `@` file search, image input with message rendering, file upload, and download
- Image, audio, and video previews, plus Android share targets
- Interactive terminal, MCP status/OAuth, Skills toggles, and plugin management
- Changes, per-file diff, inline comments, staging, commits, reverts, and base-branch review
- Completion and approval notifications with direct conversation navigation
- Multi-session runtime: one foreground and up to three background tasks, with running/approval/completed/failed/unread badges and per-task notifications
- In-app snackbars dismiss when tapping elsewhere; lock-screen restoration reloads the conversation and scrolls to the latest message
- Foreground incremental sync keeps the open conversation aligned when another device updates the same thread
- Daily Token totals that survive restarts
- Themes, font scaling, data saver, and SSH keepalive
- Phone drawer, tablet sidebar, and responsive settings

See [FEATURE_PARITY.md](docs/FEATURE_PARITY.md) for the detailed parity matrix.

## Security

- Passwords, private keys, and passphrases use AES-GCM keys generated in Android Keystore.
- App data is excluded from Android backup and device transfer.
- Host keys are pinned after explicit confirmation.
- There is no cloud relay; code and credentials are not sent to a third-party service.
- The default remote policy is `workspace-write` with `on-request` approval. Full access requires an explicit opt-in.

Use a dedicated, least-privilege remote account. Prefer Tailscale, WireGuard, or a private network instead of exposing SSH directly to the internet.

## Requirements

### Phone

- Android 8.0 (API 26) or newer
- 2GB RAM minimum; 4GB recommended
- 300–500MB free storage recommended for caches, images, and files

### Computer

- **Recommended: a Mac mini with 16GB RAM or more**, powered on 24/7 and configured not to sleep
- Other Mac/Linux hosts should provide equivalent RAM, SSD, and network stability
- At least 10GB free space for ordinary projects
- More CPU, RAM, or disk for large builds, emulators, or ML workloads
- Keep the computer powered and reachable; use a stable power source and disable automatic sleep

The current primary compatibility baseline is Codex CLI `0.164.0`. Other versions may work, but run protocol regression tests after a major Codex upgrade.

## Troubleshooting

| Symptom | Action |
| --- | --- |
| `codex: command not found` | Make Codex available on the SSH login-shell `PATH` |
| Host fingerprint changed | Verify the host SSH public key before accepting the change |
| File upload or preview fails | Confirm the SSH server exposes the SFTP subsystem |
| Conversation is locked by another client | Close the same conversation in Desktop or another client |
| Continuation does not work | Check the official daemon socket and `codex app-server proxy --help` |
| Daemon missing after reboot | Run `codex app-server daemon start` or configure a login item |

## Build from source

Requirements:

- JDK 17
- Android SDK 35

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
cd codex-andriod-over-ssh
./gradlew assembleDebug
```

Run the device regression suite:

```bash
./gradlew connectedDebugAndroidTest
```

Set these variables before building a signed release:

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

Never commit signing material or APKs.

## Documentation

- [Architecture and protocol boundaries](docs/ARCHITECTURE.md)
- [Desktop parity](docs/FEATURE_PARITY.md)
- [Pad layout specification](docs/PAD_LAYOUT.zh.md)
- [Resource and first-run optimization plan](docs/RESOURCE_AND_FIRST_RUN_PLAN.md)

## Acknowledgements

This project is based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android). Thanks to the original author for the design and implementation.

Thanks also to the [OpenAI Codex](https://github.com/openai/codex) project for the app-server protocol and open-source implementation.

- Original project: Copyright 2026 Hao Liu, Apache License 2.0
- OpenAI Codex: Copyright 2025 OpenAI, Apache License 2.0
- Fork modifications: Copyright 2026 yfszelda169

This is an unofficial community client. It is not affiliated with OpenAI and is not endorsed by OpenAI. Codex and OpenAI are trademarks of their respective owners.

## License

[Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for copyright and attribution notices.
