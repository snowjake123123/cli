# Repository Guidelines

## Project Structure & Module Organization
- jh-mail-api: API models and Feign client interfaces. Code at `jh-mail-api/src/main/java`; auto-registered via `jh-mail-api/src/main/resources/META-INF/spring.factories`.
- jh-mail-biz: Spring Boot service. Entry `com.huake.erp.mail.JhMailApplication`. Packages include `config/`, `controller/`, `service/`, `dao/`, `mq/`, `pool/`, `util/`. Resources: `application.properties` + env overrides (`application-dev.properties`, `-test`, `-prod`, `-uat`, `-overseas`).
- Root: Maven aggregator `pom.xml`, Dockerfile, `docker-compose.yml`, Checkstyle configs (`checkstyle-simple.xml`, `checkstyle-suppressions.xml`), sample assets in `eml_files/`.

## Build, Test, and Development Commands
- Build all modules: `mvn clean package -DskipTests`
- Run locally (dev): `mvn -pl jh-mail-biz spring-boot:run -Dspring-boot.run.profiles=dev`
- Run shaded jar: `java -jar jh-mail-biz/target/jh-mail-biz.jar --spring.profiles.active=dev`
- Unit tests (JUnit 5): `mvn -pl jh-mail-biz test` (single test: `-Dtest=MailUniqueIdGeneratorTest`)
- Docker (after packaging): `docker build -t jh-mail:dev .` then `docker run -p 8088:8088 -e SPRING_PROFILES_ACTIVE=overseas jh-mail:dev`

## Coding Style & Naming Conventions
- Language: Java 17; 4-space indentation; UTF-8.
- Checkstyle enforced by `checkstyle-simple.xml`: no wildcard imports; line length ≤ 200; method length ≤ 120; ≤ 8 params; braces required; avoid unused imports.
- Naming: packages `lower.case`; classes `UpperCamelCase`; methods/fields `lowerCamelCase`; constants `UPPER_SNAKE_CASE`.
- Prefer Lombok (`@Data`, `@Builder`, etc.) where already used.

## Testing Guidelines
- Framework: JUnit Jupiter. Tests live under `jh-mail-biz/src/test/java`, resources under `jh-mail-biz/src/test/resources`.
- Naming: `*Test.java`; keep tests deterministic; avoid real credentials; use `application-test.properties` and sample configs (e.g., `mail-pool-config-example.yml`).
- Aim to cover core parsing, pooling, and service logic; add regression tests for bug fixes.

## Commit & Pull Request Guidelines
- Commits: short, present-tense, specific (Chinese or English). Example: `fix: adjust connection pool timeouts` or `修改连接池配置`.
- Branches: `feature/<topic>`, `fix/<topic>` (history also uses `<user>/feature/...`).
- PRs must include: purpose and scope, linked issue, config/env implications (NACOS/DB/Redis/RocketMQ), test coverage notes, and local run steps. Include logs or sample requests when relevant.

## Security & Configuration Tips
- Do not commit secrets. Prefer env vars: `SPRING_PROFILES_ACTIVE`, `NACOS_*`, DB/Redis endpoints, RocketMQ endpoints (see `docker-compose.yml`).
- Profiles: `dev|test|uat|prod|overseas`. Start with `dev` locally; override only what you need in `application-*.properties`.
