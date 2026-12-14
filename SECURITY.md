# Security Policy

## Supported versions

Security fixes are provided for the latest published `0.5.x` release. Older
releases and development branches receive fixes at the maintainers' discretion.

| Version | Supported |
| --- | --- |
| `0.5.x` | Yes |
| `< 0.5.0` | No |

## Reporting a vulnerability

Report vulnerabilities privately through GitHub Security Advisories:

https://github.com/yfszelda169/codex-over-ssh/security/advisories/new

Do not open a public issue for credentials, authentication bypasses, host-key
verification failures, data exposure, or other vulnerabilities that could put
users at risk.

Include the App version, Android version, device model, reproduction steps,
affected data, and expected impact. Remove passwords, private keys, passphrases,
tokens, host fingerprints, personal paths, and other sensitive data before
submitting.

## Security model

- SSH passwords, private keys, and passphrases are encrypted with AES-GCM keys
  generated in Android Keystore.
- SSH host keys are pinned after an explicit SHA-256 fingerprint confirmation.
  A changed host key blocks the connection.
- App data is excluded from Android backup and device transfer.
- The client communicates with `codex app-server` over SSH stdio. When the
  official app-server daemon is available, it uses the built-in
  `codex app-server proxy` and WebSocket-over-SSH control channel.
- The App does not provide a cloud relay and does not send credentials or code
  to a third-party service.
- Remote files are transferred over the existing SSH/SFTP connection. Local
  caches and shared files remain subject to Android app-isolation and user
  permission boundaries.

## Scope

In scope:

- The Android UI, credential storage, host-key verification, SSH/SFTP
  transport, daemon proxy and WebSocket-over-SSH framing.
- Local cache and file-share handling performed by the App.
- Permission gating and data exposure caused by App behavior.

Out of scope:

- The remote host OS, OpenSSH configuration, firewall, Tailscale, WireGuard, or
  other third-party network infrastructure.
- The remote Codex CLI, `codex app-server`, its official daemon, model
  providers, API endpoints, and credentials managed outside the App.

Report vulnerabilities in those upstream components to their respective
maintainers. Report them here instead if App behavior makes the impact
significantly worse.
