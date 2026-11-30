# Security Policy

## Supported Versions

| Version | Supported |
|---------|-----------|
| Current `main` | ✅ |
| Older releases | ❌ |

## Reporting a Vulnerability

Please do not open public issues for security vulnerabilities. Open a private advisory via GitHub Security Advisories on this repository instead, and include:

- A description of the issue and affected component(s)
- Steps to reproduce
- Suggested fix or mitigation, if you have one

## Configuration Security

- `PINGRING_KEYSTORE_PASSWORD` / `PINGRING_KEY_PASSWORD` — release signing credentials. Never commit these; pass them only through CI secrets or environment variables.
- `PINGRING_KEYSTORE` — path to the release keystore. Never commit the keystore file itself.
- The app is 100% offline — no data leaves the device. No accounts, no server, no telemetry.
- Keep your signing keystore backed up securely; a lost keystore means you cannot publish updates to existing installations.
