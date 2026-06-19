# Contributing

## Prerequisites

- Java **17**
- Maven **3.9+**
- Docker (optional, for local provider image)

## Quick start

```bash
make help
make test
make package
```

## Makefile

Run `make help` for the full target list. Common targets:

| Target | Description |
|--------|-------------|
| `make help` | Show all targets |
| `make test` | Run unit tests |
| `make verify` | Run tests and packaging checks (`mvn verify`) |
| `make audit` | Scan dependencies for CVEs (`dependency-check:check`) |
| `make package` | Build provider JAR |
| `make dist` | Copy JAR into `dist/` |
| `make image` | Build local Docker provider image |
| `make clean` | Remove `target/`, `dist/` |
| `make version` | Print Maven project version |

Report: `target/dependency-check-report.html`. First run downloads the NVD database and can take several minutes. Optional: `NVD_API_KEY` env var for faster NVD sync ([nvd.nist.gov](https://nvd.nist.gov/developers/request-an-api-key)).

## Project layout

```text
src/main/java/io/github/itperspectives/yandexcaptcha/   SPI implementation
src/main/java/io/github/itperspectives/yandexcaptcha/core/  Captcha logic
src/main/resources/META-INF/services/                    Service loader registrations
src/test/java/                                           Unit tests
themes/yandex-captcha/                                   Login theme (deploy separately)
build/Provider.Dockerfile                              Scratch OCI wrapper for the JAR
.github/workflows/ci.yml                                 GitHub Actions CI
```

## Local development

```bash
make test          # fast feedback loop
make verify        # same as CI test job
make package       # produce JAR in target/
make dist          # copy JAR to dist/
make image         # docker build keycloak-yandex-captcha:local
make clean         # reset build outputs
```

### Run tests only

```bash
make test
# or
mvn -B test
```

### Build JAR without tests

```bash
make package-skip-tests
```

### Local provider image

```bash
make image
docker run --rm keycloak-yandex-captcha:local ls -la /jar
```

## CI (GitHub Actions)

Workflow: [`.github/workflows/ci.yml`](.github/workflows/ci.yml)

| Event | Pipeline |
|-------|----------|
| Pull request → `main` | `make verify` |
| Push → `main` | verify + JAR artifact + GHCR image (`<version>-sha.<short>`) |
| Tag `v*` (e.g. `v1.0.0`) | verify + GHCR image + GitHub Release with JAR + `latest` tag |

Published container:

```text
ghcr.io/it-perspectives/keycloak-yandex-captcha:<version>
```

For private packages, authenticate with a GitHub PAT (`read:packages`).

## Release

From a clean `main` branch with a `-SNAPSHOT` version in `pom.xml`:

```bash
make release-patch   # 1.0.0-SNAPSHOT -> v1.0.0 -> 1.0.1-SNAPSHOT
make release-minor   # 1.0.0-SNAPSHOT -> v1.1.0 -> 1.1.1-SNAPSHOT
make release-major   # 1.0.0-SNAPSHOT -> v2.0.0 -> 2.0.1-SNAPSHOT
```

Each target runs preflight checks first: `-SNAPSHOT` in `pom.xml`, tag not present locally or on `origin`, clean `main` (skipped for `--dry-run`).

Preview without changes:

```bash
python3 scripts/release.py patch --dry-run
```

Local only (no push):

```bash
python3 scripts/release.py patch --no-push
```

Manual bumps without releasing: `make bump-patch` / `make bump-minor` / `make bump-major`.

## Adding behavior

- Captcha orchestration: `core/CaptchaAuthenticator.java`
- Yandex API client: `core/CaptchaService.java`
- Environment config: `core/ConfigurationService.java`
- Authenticator SPI id: `yandex-captcha-username-password` (`YandexCaptchaUsernamePasswordAuthenticatorFactory.java`)

Add unit tests in `src/test/java/` for every new rule or behavior.

## License

By contributing, you agree that your contributions will be licensed under the [MIT License](LICENSE).
