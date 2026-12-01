# Security Policy

## Privacy posture

Private Librarian is designed so that **document content and embeddings never leave the device**.

- Core features do not declare the `INTERNET` permission.
- The local Room database, DataStore preferences, and file caches are excluded from Auto Backup and device-to-device transfer.
- Cleartext network traffic is denied via `network_security_config`.
- Release builds enable R8 minify/shrink and strip verbose logging.

## Supported versions

| Version | Supported |
|---------|-----------|
| 1.1.x   | ✅ |
| 1.0.x   | ⚠️ best-effort |

## Reporting a vulnerability

Please open a **private** security advisory on GitHub or email the maintainer via the profile listed in the README. Do not file public issues for unpatched vulnerabilities that could expose user documents.

Include:
1. Affected version / commit
2. Reproduction steps
3. Impact assessment (confidentiality / integrity / availability)

We aim to acknowledge reports within 7 days.
