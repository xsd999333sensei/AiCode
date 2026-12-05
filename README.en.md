<p align="center">
  <img src="docs/icon.webp" width="112" alt="SenseiCode" />
  <h1 align="center">SenseiCode</h1>
  <p align="center">
    General-purpose AI Coding Agent on Android · Linux dev environment · Local & remote SSH
  </p>
</p>

---

## Introduction

SenseiCode is a general-purpose AI Coding Agent running on Android. It puts a complete Linux development environment in your pocket: a built-in Alpine Linux container and terminal let the AI agent read and write files, run shell commands and build tools — coding, debugging and building all happen locally on your phone. Alternatively, use a remote SSH server as the execution backend and turn your phone into a mobile workstation for remote projects.

No setup required: install the app, configure a model under "AI Providers", and start developing. SenseiCode ships no model and locks you to no vendor — it supports OpenAI / Anthropic / Gemini protocols plus custom providers; models, keys and endpoints are all yours to configure.

This project is a rebrand of [AiCode](https://github.com/jieapi/aicode) (GPL-3.0) with a new name and icon. Core internals stay compatible with upstream, and in-app updates and the plugin store still use the upstream ecosystem.

## Features

- **AI Agent** — file read/write/edit, shell execution, background terminals, code & web search, image recognition, todo lists; streaming output with live Markdown rendering and automatic context compaction
- **Built-in browser** — multi-tab WebView browser the AI can navigate, click, fill and screenshot
- **Subagents** — spawn independent-context subagents for parallel research and review
- **Three run modes** — BUILD, read-only PLAN, and permission-free AUTO
- **Checkpoints & undo** — automatic file snapshots before edits, one-click rollback
- **Skills & memory** — global/project skills and long-term memory reused across sessions
- **MCP** — connect local (stdio) and remote (HTTP) MCP servers
- **Plugin system (preview)** — install plugins from local `.zip` or the plugin store
- **Model-agnostic** — OpenAI / Anthropic / Gemini compatible, custom providers, multi-key rotation
- **Terminal & container** — Termux/PRoot-based local Linux container with Alpine image, custom rootfs import
- **Remote SSH** — use a remote server as the execution backend
- **File tree & editor** — syntax highlighting, Markdown preview, `file:line` jump links
- **Git integration** — visual status, branches, history, diffs and tags
- **Cloud builds** — GitHub Actions workflow builds an APK on every push (`.github/workflows/apk.yml`)

## Download & Build

| Item | Detail |
|------|--------|
| Requirements | Android 8.0+ (API 26), arm64-v8a / x86_64 |
| APK | Run the **APK** workflow on the Actions page (or push to trigger), download `aicode-universal-debug-*.apk` from the run's Artifacts |
| Release | Tag `v*` triggers `android-release.yml` (signing secrets required) |

## Rebrand Notes

- App name, icon and `applicationId` (`com.senseicode`) fully replaced; debug builds use `com.senseicode.debug` and coexist with the official app
- Internal identifiers stay compatible: `~/.aicode` config dir, `com.aicode.*` code namespace, plugin protocol and keystore naming are unchanged
- `LICENSE` and `NOTICE` retain upstream copyright notices per GPL-3.0

## Acknowledgements

- [AiCode](https://github.com/jieapi/aicode) — the direct codebase this project is built upon
- [OpenCode](https://github.com/anomalyco/opencode) — terminal AI coding tool, the core inspiration of the upstream project
- [Termux](https://github.com/termux/termux-app) — Android terminal emulator, source of the terminal components and PRoot approach
- [Kelivo](https://github.com/Chevey339/kelivo) — cross-platform LLM chat client, UI design reference
- DeepSeek Harness — AI coding client used to develop this fork (rebrand and upstream sync); a development tool, not a runtime dependency

## License

Licensed under [GPL-3.0](LICENSE), inherited from upstream AiCode.
