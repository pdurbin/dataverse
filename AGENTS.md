# Agent guide: dataverse

This file is for AI coding agents (Claude Code, Codex, GitHub Copilot, Cursor and others) working in this repository. Humans: start with [CONTRIBUTING.md](CONTRIBUTING.md) and the [Developer Guide](https://guides.dataverse.org/en/latest/developers/).

This is the Dataverse backend: a Jakarta EE application on Payara, with its native API under `/api`. The modern user interface lives in [dataverse-frontend](https://github.com/IQSS/dataverse-frontend) and calls this API only through [dataverse-client-javascript](https://github.com/IQSS/dataverse-client-javascript).

## Full-stack work

Most features for the modern UI touch all three repositories. Follow the [Full-Stack Development](doc/sphinx-guides/source/developers/full-stack.rst) page of the Developer Guide: it covers running the stack locally, adding an endpoint, wrapping it in the client, and using an unreleased client in the frontend.

## Running and testing

- Java 21, Maven and Docker. Start everything with `mvn -Pct clean package docker:run` ([Quickstart](doc/sphinx-guides/source/developers/dev-environment.rst)). The API is then at http://localhost:8080/api.
- Unit tests: `mvn test`. API integration tests (`*IT` classes in `src/test/java/edu/harvard/iq/dataverse/api`) run against that running instance, for example `mvn test -Dtest=InfoIT`. See [testing](doc/sphinx-guides/source/developers/testing.rst).

## Adding or changing an API endpoint

- Put it in the matching resource class in `src/main/java/edu/harvard/iq/dataverse/api` with OpenAPI annotations ([API design](doc/sphinx-guides/source/developers/api-design.rst)). Business logic and permission checks belong in a Command, not in the resource class.
- Add a REST Assured test to the matching `*IT` class.
- Document it in the API Guide, usually [native-api.rst](doc/sphinx-guides/source/api/native-api.rst).
- Add a release note snippet in [doc/release-notes](doc/release-notes/README.md).

## Pull requests

Branch from `develop`, named `<issue number>-<short description>`, and open the pull request against `develop` ([version control](doc/sphinx-guides/source/developers/version-control.rst)). Say if you used an AI agent.
