<p align="center">
  <img src="docs/icon.webp" width="112" alt="SenseiCode" />
  <h1 align="center">SenseiCode</h1>
  <p align="center">
    Android 上的通用 AI Coding Agent · Linux 开发环境 · 支持本地与远程 SSH
  </p>
</p>

---

## 简介

SenseiCode 是运行在 Android 上的通用 AI Coding Agent，把一套完整的 Linux 开发环境装进手机：内置 Alpine Linux 容器与终端，AI Agent 能读写文件、执行 Shell 命令、运行构建工具，写代码、调试到构建都在手机本地完成；也可改用远程 SSH 服务器作为执行后端，把手机变成远程项目的移动工作站。

上手无需任何准备：装上 App、在「AI 供应商」配好模型即可直接开发，不用电脑，也不用自己搭建环境。SenseiCode 不内置模型、不绑定供应商，支持 OpenAI / Anthropic / Gemini 三类协议与自定义供应商，模型、密钥与端点都由你自行配置。

本项目基于 [AiCode](https://github.com/jieapi/aicode) 二次开发（GPL-3.0），更换了品牌与图标，功能与上游保持同步能力；应用内更新、插件商店等仍沿用上游生态。

## 功能特性

### AI Agent

- **AI Agent** — 内置文件读写与编辑、Shell 执行、后台终端、代码与网页搜索、图片识别、待办清单等工具；流式输出并实时渲染 Markdown，长对话自动压缩上下文
- **内置浏览器** — 内置多标签 WebView 浏览器，AI 可导航、点击、填表与截图，直接在网页上完成操作
- **子代理并行** — 主会话可派生独立上下文的子代理在后台并行调研、审查或对比方案
- **三种运行模式** — BUILD 正常开发、PLAN 只读规划、AUTO 免授权全放行，按信任程度切换 AI 权限
- **检查点与撤销** — Agent 改代码前自动记录文件快照，对话中可一键回滚代码、对话或两者
- **技能与自动记忆** — 支持全局/项目级技能（Skills）与长期记忆，AI 可跨会话复用经验与项目约定
- **MCP 协议** — 支持连接本地（stdio）与远程（HTTP）MCP 服务器，动态扩展 AI 工具能力
- **插件系统（预览）** — 从本地 `.zip` 或插件商店安装插件，带来技能、子代理、AI 工具、MCP 服务器与设置页等能力

### 模型与供应商

- **模型无关** — 不内置模型、不绑定供应商，模型、密钥与端点自行配置
- **协议兼容** — 兼容 OpenAI / Anthropic / Gemini 三类协议，支持自定义供应商与多 Key 轮换

### 开发环境

- **内置终端与容器** — 基于 Termux 与 PRoot 的本地 Linux 容器，内置 Alpine 镜像，支持导入自定义 rootfs
- **远程 SSH 模式** — 把远程服务器作为执行后端，命令、文件与终端都作用于远端项目
- **文件树与代码编辑器** — 语法高亮、Markdown 预览，AI 回复里的 `文件:行号` 链接可直接跳转
- **Git 集成** — 可视化管理状态、分支、提交历史、差异与标签
- **云端构建** — 配有 GitHub Actions 工作流，push 即自动构建 APK（`.github/workflows/apk.yml`）

## 下载与构建

| 项目 | 说明 |
|------|------|
| 系统要求 | Android 8.0+（API 26），arm64-v8a / x86_64 |
| APK 获取 | 仓库 Actions 页面运行 **APK** 工作流（或 push 自动触发），在对应 run 的 Artifacts 下载 `aicode-universal-debug-*.apk` |
| 正式发版 | 打 `v*` tag 走 `android-release.yml`（需自行配置签名 secrets） |

## 二次开发说明

- 应用名、图标、包名（`applicationId = com.senseicode`）已整体更换；debug 包为 `com.senseicode.debug`，可与官方版同机共存
- 内部标识保持兼容：配置目录 `~/.aicode`、代码包名 `com.aicode.*`、插件协议与 keystore 文件名约定未改动，插件与数据迁移不受影响
- `LICENSE` 与 `NOTICE` 保留上游版权声明，符合 GPL-3.0 要求

## 致谢

- [AiCode](https://github.com/jieapi/aicode) — 本项目的直接底座，二次开发基于其源码
- [OpenCode](https://github.com/anomalyco/opencode) — 终端 AI 编码工具，上游项目的核心灵感来源
- [Termux](https://github.com/termux/termux-app) — Android 终端模拟器，提供了终端组件与 PRoot 方案
- [Kelivo](https://github.com/Chevey339/kelivo) — 跨平台 LLM 聊天客户端，AI 对话界面设计参考
- DeepSeek Harness — AI 编码客户端，本项目的品牌改造与上游同步等二次开发工作借助其完成（开发工具，非运行依赖）

## 开源协议

本项目基于 [GPL-3.0](LICENSE) 协议开源，沿用上游 AiCode 的许可。
