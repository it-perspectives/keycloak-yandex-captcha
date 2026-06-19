# keycloak-yandex-captcha

Keycloak SPI provider: **username/password login with Yandex Smart Captcha**.

Replaces the default browser authentication form with a flow that verifies [Yandex Smart Captcha](https://yandex.cloud/en/docs/smartcaptcha/) before accepting credentials.

## Requirements

- Keycloak **26.5.x**
- Java **17** runtime for Keycloak
- Yandex Smart Captcha site key and secret key

## What it does

| Component | Provider ID | Role |
|-----------|-------------|------|
| Authenticator | `yandex-captcha-username-password` | Shows captcha widget on login, verifies token server-side, then validates username/password |

### Features

- Yandex Smart Captcha widget on the login form
- Server-side token verification via Yandex API
- IP whitelist (skip captcha for trusted networks)
- Per-IP rate limiting on failed attempts
- X-Forwarded-For / X-Real-IP support with trusted proxy configuration

## Installation

### Option A — JAR (recommended)

1. Download `keycloak-yandex-captcha-*.jar` from [GitHub Releases](https://github.com/it-perspectives/keycloak-yandex-captcha/releases) or build locally (see [CONTRIBUTING.md](CONTRIBUTING.md)).
2. Copy the JAR into Keycloak providers directory:

   ```text
   /opt/keycloak/providers/keycloak-yandex-captcha.jar
   ```

3. Copy the login theme:

   ```text
   /opt/keycloak/themes/yandex-captcha/
   ```

4. Rebuild the optimized server image:

   ```bash
   /opt/keycloak/bin/kc.sh build
   ```

5. Start Keycloak (`kc.sh start` or your container entrypoint).

### Option B — OCI provider image

Published images:

```text
ghcr.io/it-perspectives/keycloak-yandex-captcha:<version>
```

The image is a scratch wrapper with the JAR under `/jar/`. Extract it into your Keycloak build context or multi-stage Dockerfile:

```bash
docker pull ghcr.io/it-perspectives/keycloak-yandex-captcha:1.0.0
docker create --name kyc-tmp ghcr.io/it-perspectives/keycloak-yandex-captcha:1.0.0
docker cp kyc-tmp:/jar/. ./providers/
docker rm kyc-tmp
/opt/keycloak/bin/kc.sh build
```

## Configuration

### Environment variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `KEYCLOAK_YANDEX_CAPTCHA_SITE_KEY` | yes | — | Public site key for the captcha widget |
| `KEYCLOAK_YANDEX_CAPTCHA_SECRET_KEY` | yes | — | Secret key for server-side verification |
| `KEYCLOAK_YANDEX_CAPTCHA_WHITELIST` | no | — | Comma-separated IPs or CIDR ranges to skip captcha |
| `KEYCLOAK_YANDEX_CAPTCHA_MAX_ATTEMPTS` | no | `10` | Max failed captcha attempts per IP within the rate limit window |
| `KEYCLOAK_YANDEX_CAPTCHA_RATE_LIMIT_WINDOW` | no | `60000` | Rate limit window in milliseconds |
| `KEYCLOAK_YANDEX_CAPTCHA_TRUSTED_PROXIES` | no | private IPs | Comma-separated proxy IPs trusted for X-Forwarded-For |

### Realm settings

1. **Authentication flow** — replace the default "Username Password Form" execution with **Authentication form (Yandex Captcha)** (`yandex-captcha-username-password`).
2. **Login theme** — set realm login theme to `yandex-captcha`.

## Development

See [CONTRIBUTING.md](CONTRIBUTING.md) for build, test, release, and CI.

## License

MIT — see [LICENSE](LICENSE).
