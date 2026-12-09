# Gemini developer tools

Each tool is a standalone executable with one responsibility. Gradle build and
server workflows stay in Gradle or the active development workflow rather than
being wrapped by these tools.

## mixin-audit

Validates Mixin targets, `@Shadow` members, accessors, injection selectors,
client/server configuration, and concrete `INVOKE`/constant targets against the
current mapped Minecraft JAR.

Build from the repository root:

```text
go build -C tools -trimpath -ldflags="-s -w" -o ../bin/mixin-audit.exe .
```

Run:

```text
bin\mixin-audit.exe
bin\mixin-audit.exe --verbose
bin\mixin-audit.exe GeminiEventModule
bin\mixin-audit.exe --module GeminiEventModule --module GeminiComponentModule
bin\mixin-audit.exe --exclude GeminiNetworkModule
```

With no module selection, every `Gemini*` module is audited. Exclusions are
never built into the tool; pass one or more `--exclude` flags explicitly.
