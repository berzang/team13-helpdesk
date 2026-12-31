# Tools and Dependencies

## How the tools work together

| Step | Tool | Input | Output | Used by the next step |
| --- | --- | --- | --- | --- |
| Plan | Jira | Requirement or defect | Card with acceptance criteria, for example `KAN-25` | The card ID is in the branch name and in the commit messages |
| Change | Git and GitHub | Branch with small commits | Pull request | Starts GitHub Actions |
| Build | Maven wrapper, Java 21 | Source code of the pull request | JAR file | Tests |
| Test | JUnit, AssertJ, MockMvc; Selenium with Chrome; H2 and PostgreSQL | JAR and test code | Test report on the pull request | A failed test stops the image job |
| Coverage | JaCoCo | Test run | Lines covered, shown in the CI summary | Review |
| Package | Docker and Docker Compose | Tested source revision | Image with the revision in `APP_VERSION` | Smoke test |
| Check | `scripts/smoke-test.sh`, `scripts/change-version.sh` | Running containers | Health, version, login, ticket, rollback | Review and merge |
| Release | GitHub Actions and GitHub Releases | Tag on `main` | Image, JAR file, checksums | [Installation and rollback](release.md) |

The pipeline is described in [ci.yml](../../.github/workflows/ci.yml), [release.yml](../../.github/workflows/release.yml) and [rollback-rehearsal.yml](../../.github/workflows/rollback-rehearsal.yml).

## Libraries in the product

The JAR file contains 82 libraries. Most of them come with Spring Boot. The licenses were read from the Maven files of the libraries on 2026-12-30.

| Library | Purpose | License |
| --- | --- | --- |
| Spring Boot 4.2.0 with Spring Framework, Spring Security and Spring Data | Web, login, database access | Apache 2.0 |
| Hibernate ORM 7.4 | Objects in the database | Apache 2.0 |
| Jackson 3.1 | JSON | Apache 2.0 |
| HikariCP 7.1 | Database connections | Apache 2.0 |
| Logback 1.6 and SLF4J 2.0 | Logs | EPL 2.0 or LGPL 2.1; MIT |
| H2 2.5 | Database for development and tests | MPL 2.0 or EPL 1.0 |
| PostgreSQL driver 42.7 | Connection to PostgreSQL | BSD 2-Clause |
| Jakarta APIs, JAXB, AspectJ, ANTLR | Used by Hibernate and Spring | EPL 2.0, EDL 1.0, BSD 3-Clause |

The other libraries use Apache 2.0, MIT, BSD or CC0. All of them are open source and are used without changes. The web page uses no external library.

## Tools and images that are not part of the source code

| Tool | Purpose | License |
| --- | --- | --- |
| JUnit 6.1 | Tests | EPL 2.0 |
| AssertJ 3.27, Mockito 5.24 | Tests | Apache 2.0, MIT |
| Selenium 4.51 | Browser test | Apache 2.0 |
| Google Chrome with ChromeDriver | Browser for the test, not delivered with the product | Google Chrome Terms of Service; BSD 3-Clause |
| JaCoCo | Coverage | EPL 2.0 |
| Image `eclipse-temurin:21` | Java in the container | GPL 2.0 with Classpath Exception |
| Image `postgres:17-alpine` | Database in the container | PostgreSQL License |
