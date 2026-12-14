# Privacy Policy / 隐私政策

**Effective date / 生效日期：2026-12-14**

This policy applies to the Codex over SSH Android application
(`com.codex.remote`), version `0.5.x`, and later versions that link to this
document.

本政策适用于 Codex over SSH Android 应用（包名 `com.codex.remote`）`0.5.x`
及之后引用本政策的版本。

## 中文

### 1. 概要

Codex over SSH 是一个远程客户端。它不创建账号，不运行开发者服务器，也不包含
广告、分析、崩溃上报或用户追踪 SDK。App 通过 SSH 直接连接用户自己配置的
Codex 主机；开发者不接收、不出售、不租借用户的数据。

用户发送的消息、代码、文件和审批请求会从手机发送到用户选择的 Codex 主机。
该主机及其连接的模型提供方如何处理数据，由用户自己的主机配置和服务条款决定。

### 2. App 在设备上保存的数据

为实现连接、恢复会话和显示缓存，App 可能在 Android 应用私有目录保存：

- 连接配置：名称、主机地址、SSH 端口、用户名、平台、主机指纹。
- SSH 密码、私钥和私钥口令：使用 Android Keystore 中不可导出的 AES-GCM
  密钥加密后保存。
- 应用设置：语言、主题、字号、流量节省、SSH keepalive、通知和权限偏好。
- 会话缓存：远端项目、会话、消息时间线和最近选择状态。
- 发送失败的草稿、附件引用和待重试内容。
- 今日 Token 收发统计及本地时间信息。
- 用户主动预览或下载的远端文件缓存。

这些数据只用于 App 功能，不用于广告或画像。连接密码、私钥和口令不会以明文
写入 DataStore。

### 3. 数据何时离开设备

只有用户主动连接或操作时，App 才会通过 SSH/SFTP 向用户配置的 Codex 主机发送：

- SSH 认证信息和主机指纹校验。
- 输入的消息、项目与会话请求、审批结果。
- 用户选择的图片、附件、文件或分享内容。
- 终端、Git、MCP、Skills、Plugins 和会话操作所需的协议请求。

开发者不运营云中转、代理或数据接收服务器，也不会主动收到上述内容。

只有在你主动点击“设置 → 关于 → 检查更新”或“下载并安装”时，App 才会访问 GitHub API 和 GitHub Releases 获取版本信息与更新 APK。该请求不包含 SSH 密码、私钥、主机信息、会话内容或本地文件；下载的 APK 会在安装前校验包名、版本号和签名。

如果用户点击外部链接，浏览器或对应第三方服务将按其自身隐私政策处理数据。
Google Play、GitHub 或其他应用商店也可能依据其平台政策处理安装和诊断信息；
这些不是本 App 内置的追踪 SDK。

### 4. Android 权限

当前版本只请求以下权限：

- `INTERNET`：连接用户指定的 SSH 主机。
- `ACCESS_NETWORK_STATE`：判断 Wi-Fi/移动网络并执行流量节省策略。
- `POST_NOTIFICATIONS`：显示任务完成和审批通知；用户可拒绝。
- `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_DATA_SYNC`、`WAKE_LOCK`：
  在任务运行或保持连接时避免被系统过早挂起。

App 不请求定位、联系人、相机、麦克风、短信或广泛存储访问权限。文件通过
Android 系统选择器由用户主动选择。

### 5. 安全措施

- SSH 凭据使用 Android Keystore 支持的 AES-GCM 加密保存。
- SSH 主机指纹首次连接时由用户确认，之后固定；指纹变化会阻止连接。
- App 不允许明文 HTTP 流量。
- Android 备份和设备迁移不包含 App 数据。
- App 不提供开发者云中转。

没有任何系统能保证绝对安全。设备被 root、系统被攻破、设备处于解锁状态或
恶意无障碍服务获得控制权时，本地加密不能提供绝对保护。

### 6. 保存期限与删除

本地数据会保留到用户删除连接、清理 App 缓存、清除 App 数据或卸载 App。
清除 App 数据会同时删除本地缓存和设置，并可能使原有加密凭据无法恢复。

远端 Codex 主机、会话、仓库文件、模型提供方记录和主机日志不在 App 的控制范围内；
删除 App 或本地数据不会删除远端主机上的内容。用户需自行在远端主机和相关服务中
执行删除。

### 7. 出售、共享与儿童

开发者不出售、租借或共享用户数据，也不会用 App 数据建立广告画像。App 面向
开发者和技术用户，不面向 13 岁以下儿童，也不会有意收集儿童个人信息。

### 8. Google Play Data Safety 对照

用于填写 Google Play Data Safety 时，当前 `0.5.0` 实现可对应为：

- 开发者收集的数据：无。
- 开发者共享的数据：无。
- 用户主动发送到自有主机的内容：属于 App 功能，不发送给开发者。
- 账号创建：无。
- 广告或分析：无。
- 传输安全：SSH/SFTP。
- 本地凭据安全：Android Keystore + AES-GCM。
- 删除方式：清除 App 数据或卸载 App。

如果以后加入广告、分析、崩溃上报、云同步或其他收集行为，本政策和商店声明
必须先同步更新。

### 9. 联系方式与政策变更

一般隐私问题请通过以下地址联系：

https://github.com/yfszelda169/codex-over-ssh/issues

请不要在公开 Issue 中提交密码、私钥、token、主机指纹或其他敏感信息。
安全问题请使用仓库的 GitHub Security Advisories。

本政策发生实质变化时，会更新本文件顶部的生效日期。

---

## English

### 1. Summary

Codex over SSH is a remote client. It does not create an account, operate a
developer-controlled server, or include advertising, analytics, crash-reporting,
or user-tracking SDKs. The app connects directly over SSH to a Codex host
configured by the user. The developer does not receive, sell, or rent user data.

Messages, code, files, and approval requests are sent from the phone to the
Codex host selected by the user. How that host and its configured model
providers process data is governed by the user's host configuration and the
applicable provider terms.

### 2. Data stored on the device

To provide connections, restore conversations, and display cached content, the
app may store the following in Android app-private storage:

- Connection details: name, host, SSH port, username, platform, and host
  fingerprint.
- SSH passwords, private keys, and passphrases, encrypted with a non-exportable
  AES-GCM key in Android Keystore.
- App settings: language, theme, font scaling, data saver, SSH keepalive,
  notification, and permission preferences.
- Conversation caches: remote projects, conversations, message timelines, and
  the most recently selected item.
- Failed drafts, attachment references, and messages waiting to be retried.
- Today's input, output, and total token counts with local timestamps.
- Remote-file caches that the user explicitly previews or downloads.

This data is used only for app functionality, not advertising or profiling.
Passwords, private keys, and passphrases are not written to DataStore in plain
text.

### 3. When data leaves the device

The app sends data over SSH/SFTP to the Codex host configured by the user only
when the user connects or performs an action. This may include:

- SSH authentication information and host-fingerprint verification.
- Messages, project and conversation requests, and approval decisions.
- Images, attachments, files, and shared content selected by the user.
- Protocol requests needed for terminal, Git, MCP, Skills, Plugins, and
  conversation operations.

The developer does not operate a cloud relay or data-receiving server and does
not receive this content by default.

If the user opens an external link, the browser or third-party service handles
the data under its own privacy policy. Google Play, GitHub, or another app store
may process installation and diagnostic information under its platform policy;
the app itself does not include a tracking SDK for this purpose.

### 4. Android permissions

The current version requests only:

- `INTERNET` to connect to the user's SSH host.
- `ACCESS_NETWORK_STATE` to distinguish Wi-Fi from metered networks and apply
  data-saver policy.
- `POST_NOTIFICATIONS` to show completion and approval notifications; the user
  may deny this permission.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, and `WAKE_LOCK` to keep
  active work and connections from being suspended prematurely.

The app does not request location, contacts, camera, microphone, SMS, or broad
storage access. Files are selected by the user through Android system pickers.

### 5. Security measures

- SSH credentials are encrypted with AES-GCM using Android Keystore.
- SSH host fingerprints are confirmed by the user and pinned. A changed
  fingerprint blocks the connection.
- The app does not allow cleartext HTTP traffic.
- Android backup and device transfer exclude app data.
- The app does not provide a developer-operated cloud relay.

No system can guarantee absolute security. Local encryption cannot provide
complete protection when a device is rooted, the operating system is
compromised, the device is unlocked, or a malicious accessibility service gains
control.

### 6. Retention and deletion

Local data remains until the user deletes a connection, clears app cache, clears
app data, or uninstalls the app. Clearing app data also removes local caches and
settings and may make existing encrypted credentials unrecoverable.

Remote Codex hosts, conversations, repository files, provider records, and host
logs are outside the app's control. Uninstalling the app or deleting local data
does not delete content from the remote host. Users must delete that content on
the host and in the relevant services themselves.

### 7. Sale, sharing, and children

The developer does not sell, rent, or share user data and does not use app data
to create advertising profiles. The app is intended for developers and technical
users, is not directed to children under 13, and does not knowingly collect
personal information from children.

### 8. Google Play Data Safety mapping

For the current `0.5.0` implementation, the Google Play Data Safety form can be
summarized as:

- Data collected by the developer: none.
- Data shared by the developer: none.
- Content sent by the user to a user-controlled host: app functionality, not
  sent to the developer.
- Account creation: none.
- Advertising or analytics: none.
- In-transit protection: SSH/SFTP.
- Local credential protection: Android Keystore + AES-GCM.
- Deletion method: clear app data or uninstall the app.

If advertising, analytics, crash reporting, cloud sync, or any other collection
is added later, this policy and the store declarations must be updated first.

### 9. Contact and policy changes

For general privacy questions, contact:

https://github.com/yfszelda169/codex-over-ssh/issues

Do not post passwords, private keys, tokens, host fingerprints, or other
sensitive information in a public issue. For security issues, use the
repository's GitHub Security Advisories.

When this policy changes materially, the effective date at the top of this file
will be updated.
