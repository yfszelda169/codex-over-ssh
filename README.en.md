# Codex over SSH

**Bring your Codex workspace on your computer to your phone.**

Your phone handles viewing, composing, files, and approvals. Code, credentials, tool calls, and task execution stay on your own computer.

[中文](README.md) | [**English**](README.en.md)

> Current version: `0.5.10`
>
> [Privacy Policy](PRIVACY.md)

[![Android CI](https://github.com/yfszelda169/codex-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-over-ssh/actions/workflows/android.yml)
[![GitHub release](https://img.shields.io/github/v/release/yfszelda169/codex-over-ssh)](https://github.com/yfszelda169/codex-over-ssh/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

## What it is

Codex over SSH is an Android remote client. It connects to your Codex host over SSH and uses the official `codex app-server` protocol to load projects and conversations, send messages, stream output, and handle approvals.

| Good fit | Not a good fit |
| --- | --- |
| You already use Codex CLI on a Mac, Linux, or Windows host | You want Codex or an agent to run entirely on the phone |
| You want to check progress, reply, and approve actions from a phone | You do not have a reachable Codex host |
| You can reach the host over a LAN, Tailscale, or WireGuard | You cannot use SSH or private networking |

- No agent runs on the phone, and the phone does not need Node.js, Codex, or project dependencies.
- Projects and conversations are imported from remote Codex history and grouped by working directory.
- SSH credentials are encrypted with Android Keystore and never pass through a third-party cloud relay.
- The phone opens conversations from a drawer; settings manage connections, language, themes, and data use.

## Quick start

> [!IMPORTANT]
> **Confirm that the phone can reach the Codex SSH host first.**
>
> - A direct connection works when both devices are on the same LAN.
> - For remote access, configure Tailscale, Headscale, or WireGuard first.
> - If WireGuard is used in mainland China, the Codex SSH host must also be in mainland China.
> - Do not expose SSH port 22 directly to the public internet.

### 1. One-click host setup (recommended)

Windows and macOS users can prepare the host with **Codex Remote Helper**:

- Open [Codex Remote Helper](https://github.com/yfszelda169/codex-remote-helper), download the build for your platform, and run it.
- Click **Prepare**.
- The Helper checks and, when needed, installs Codex, enables SSH and SFTP, starts the official `app-server` daemon, and shows the host, port, username, and host fingerprint.
- To create a connection key, click **Generate phone key**, copy the `.key` file from Downloads to the phone, and choose **Read from key file** in the app.

The Helper console listens only on `127.0.0.1` and never sends the private key over the network. If you do not have a desktop or prefer manual setup, continue with the steps below.

### 2. Host requirements

- macOS or Linux (recommended), or a working Windows OpenSSH setup.
- OpenSSH Server with password or PEM/OpenSSH private-key authentication.
- SFTP enabled.
- Codex CLI installed and signed in.
- A reachable network path from the phone: LAN, Tailscale, WireGuard, or port forwarding.

Check the host from its login shell:

```bash
codex --version
codex app-server proxy --help
```

### 3. Install the app

Download the latest APK from [GitHub Releases](https://github.com/yfszelda169/codex-over-ssh/releases). For tablets, see [Codex over SSH Pad](https://github.com/yfszelda169/codex-over-ssh-pad).

Android 8.0 and newer can install it directly. Android may ask you to allow installation from the browser or file manager.

### 4. Connect and complete the first action

Enter the host, SSH port, username, and either a password or an OpenSSH/PEM private key.

On the first connection, the app displays the host's SHA-256 fingerprint. Credentials are sent only after you confirm it.

After connecting, remote projects and conversations appear in the sidebar or drawer. Open a conversation, type a message, and send it. Codex streams output back, and any action that needs approval appears in the conversation.

## How it works

```mermaid
flowchart LR
  A[Android app<br/>view, compose, approve] -->|SSH + SFTP| B[Your Codex host]
  B --> C[codex app-server<br/>stdio by default]
  B -.-> D[codex app-server proxy]
  D --> E[Official app-server daemon]
  C --> F[Projects, Codex login, tools, approvals]
  E --> F
```

Normal connections start `codex app-server --listen stdio://` on the host. If the host already runs the official daemon, the app reconnects through `codex app-server proxy` and the WebSocket control channel so a task can continue after the phone disconnects. The app does not install an extra daemon, bridge, or `nc`.

## Features

- Browse projects and conversations, with archive, pin, rename, fork, and context compaction.
- Streaming output, steering, Plan, Goals, stop, and complete approvals.
- Models, reasoning effort, service tiers, permission profiles, and remote Codex reply language.
- Remote `@` file search, image input, file upload, and download.
- Image, audio, and video previews, plus inbound Android text, image, and file sharing.
- Interactive terminal, MCP status and OAuth, Skills toggles, and plugin browsing/install.
- Changes page, per-file diff, inline comments, staging, commit, revert, and base-branch review.
- Completion and approval notifications, daily Token totals, themes, font scaling, data saver, and SSH keepalive.
- Multi-session runtime: one foreground and up to three background tasks, with running, approval, completed, failed, and unread states in the sidebar.
- In-app snackbars dismiss when tapping elsewhere; lock-screen or long-background restoration reloads and scrolls to the latest message.
- Follow-up messages sent while a turn is running wait for the turn id, and timed-out or failed messages are persisted across restarts and upgrades.
- When another device updates the same thread, the open conversation reacts to remote state changes and falls back to a 4-second foreground incremental sync.
- Settings → About → Check for updates: fetch new releases from GitHub Releases, verify package ID, version code, and signing certificate, then hand the APK to Android for an in-place update.
- Phone drawer navigation, plus font scaling, themes, language, data saver, and SSH keepalive settings.

## Screenshots

| First setup | Projects and conversations | Settings and language |
| --- | --- | --- |
| <img src="docs/images/01-onboarding-welcome.png" width="240" alt="First setup"> | <img src="docs/images/05-workspace-drawer.png" width="240" alt="Projects and conversations"> | <img src="docs/images/06-settings.png" width="240" alt="Settings and language"> |

## Languages and remote language

The interface supports Simplified Chinese, Traditional Chinese, English, French, Russian, German, Spanish, and Japanese.

The first launch follows the system language and falls back to English when the system language is unsupported. Settings → Local settings → Language switches the interface at any time and persists after restart.

Settings → Remote settings → Reply language writes the remote Codex global `instructions`. Existing instructions are preserved, and the change applies to new sessions.

## Continue after disconnect

In ordinary stdio mode, the app-server process ends when SSH disconnects, so a running task may be interrupted.

With the official app-server daemon, a task can continue on the computer while the phone is locked or offline. The app reconnects through `codex app-server proxy` without `nc` or another bridge.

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

- `bootstrap` starts a detached managed process. It is not the same as a macOS LaunchAgent or a systemd boot service.
- To keep it running after a reboot, add a login item or run `codex app-server daemon start` after signing in.
- Continuation is primarily tested on macOS/Linux. Windows can use the basic SSH path, but automatic daemon detection is not the primary supported path.

## Security, privacy, and permissions

- Passwords, private keys, and passphrases use AES-GCM keys generated in Android Keystore.
- Android backup and device transfer exclude app data.
- SSH host keys are pinned after explicit confirmation; a changed key blocks the connection.
- There is no cloud relay; code and credentials are not sent to a third-party service.
- The default remote policy is `workspace-write` with `on-request` approval. Full access requires an explicit opt-in.
- The app requests network, network-state, notification, foreground data-sync, and wake-lock permissions. It requests the “install unknown apps” permission only when you explicitly install a GitHub update, and does not request broad storage access.

Use a dedicated, least-privilege remote account and prefer Tailscale, WireGuard, or a private network for SSH.

## Requirements

### Phone

- Android 8.0 (API 26) or newer.
- 2GB RAM can run the app; 4GB is more comfortable.
- 300–500MB free storage is recommended for caches, images, and files.

### Host

- A Mac mini with 16GB RAM or more is recommended, powered on 24/7 and configured not to sleep.
- Other Mac/Linux hosts should provide equivalent RAM, SSD, and network stability.
- At least 10GB free space for ordinary projects; large builds, emulators, or ML workloads need more.
- Use a stable power source and disable automatic sleep.

The current primary compatibility baseline is Codex CLI `0.164.0`. Other versions usually connect, but run protocol regression tests after a major Codex upgrade.

## Troubleshooting

| Symptom | Action |
| --- | --- |
| `codex: command not found` | Make Codex available on the SSH login-shell `PATH` |
| Host fingerprint changed | Verify the host SSH public key before accepting the change |
| File upload or preview fails | Confirm the SSH server exposes the SFTP subsystem |
| Conversation is locked by another client | Close the same conversation in Desktop or another client |
| Continuation does not work | Check the official daemon socket and `codex app-server proxy --help` |
| Daemon missing after host reboot | Run `codex app-server daemon start` or configure a login item |

## Documentation

- [Setup and deployment Wiki](https://github.com/yfszelda169/codex-over-ssh/wiki)
- [Architecture and protocol boundaries](docs/ARCHITECTURE.md)
- [Desktop parity matrix (Chinese)](docs/DESKTOP_PARITY.zh.md)
- [Desktop parity](docs/FEATURE_PARITY.md)
- [Resource and first-run optimization plan](docs/RESOURCE_AND_FIRST_RUN_PLAN.md)

## Feedback

File reproducible bugs and usage questions in [GitHub Issues](https://github.com/yfszelda169/codex-over-ssh/issues).

Remove passwords, private keys, host fingerprints, personal paths, and other sensitive data before posting. Include:

- App version, Android version, and phone model
- Host OS and remote Codex version
- Reproduction steps, actual result, and error text

## Acknowledgements

This project is based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android).

Thanks also to [OpenAI Codex](https://github.com/openai/codex) for the app-server protocol and open-source implementation.

- Original project: Copyright 2026 Hao Liu, Apache License 2.0
- OpenAI Codex: Copyright 2025 OpenAI, Apache License 2.0
- Fork modifications: Copyright 2026 yfszelda169

This is an unofficial community client. It is not affiliated with or endorsed by OpenAI. Codex and OpenAI are trademarks of their respective owners.

## License

[Apache License 2.0](LICENSE). Copyright and attribution details are in [NOTICE](NOTICE).
