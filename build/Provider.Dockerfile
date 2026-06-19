FROM scratch

ARG VERSION=0.0.0

COPY *.jar /jar/
LABEL org.opencontainers.image.title="keycloak-yandex-captcha"
LABEL org.opencontainers.image.description="Keycloak SPI: username/password authentication with Yandex Smart Captcha"
LABEL org.opencontainers.image.source="https://github.com/it-perspectives/keycloak-yandex-captcha"
LABEL org.opencontainers.image.version="${VERSION}"
LABEL org.opencontainers.image.purl="pkg:maven/io.github.itperspectives/keycloak-yandex-captcha@${VERSION}"
