# Config Server repository layout

This directory is the local development search path for the Git-backed Config Server. In a shared environment, `CONFIG_REPO_URI` may point to a separate read-only Git repository with the same layout and `CONFIG_REPO_SEARCH_PATHS` may be set to `.`.

Use Spring Cloud Config's standard file names:

- `application.yml` for settings shared by applications.
- `<application>.yml` for settings shared across that application's profiles.
- `<application>-<profile>.yml` for profile-specific settings.

Only non-secret configuration belongs here. Supply credentials, signing keys and other secrets through the runtime secret store as environment variables or mounted files. Keep the Git backend private to the service network.

For local development from the repository root in PowerShell:

```powershell
$env:CONFIG_REPO_URI = "file:///" + ((Resolve-Path .).Path -replace '\\', '/')
$env:CONFIG_REPO_SEARCH_PATHS = "deploy/config-repo"
./mvnw.cmd -pl platform-services/config-server spring-boot:run
```

The Config Server listens on port `8888` by default. `CONFIG_REPO_URI` is required. Remote Git repositories are cloned during startup so an invalid or unavailable remote fails fast. A local `file:` URI is read directly and must point to an existing Git repository.
