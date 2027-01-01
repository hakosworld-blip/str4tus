<p align="center">
  <img src="docs/readme/banner.webp" width="100%" alt="str4tus, OpenCode on your phone and computer">
</p>

<p align="center">
  <a href="../../releases/latest"><img src="https://img.shields.io/github/v/release/hakosworld-blip/str4tus?include_prereleases&display_name=release&style=flat-square&labelColor=141413&label=release&color=4a7dfb" alt="Latest release"></a>
  <a href="../../releases"><img src="https://img.shields.io/github/downloads/hakosworld-blip/str4tus/total?style=flat-square&labelColor=141413&label=downloads&color=3fb98b" alt="Downloads"></a>
  <a href="../../stargazers"><img src="https://img.shields.io/github/stars/hakosworld-blip/str4tus?style=flat-square&labelColor=141413&label=stars&color=e0a33a" alt="Stars"></a>
  <img src="https://img.shields.io/badge/Android-8%2B-F0EEE6?style=flat-square&labelColor=141413" alt="Android 8+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-F0EEE6?style=flat-square&labelColor=141413" alt="GPL-3.0 license"></a>
</p>

<p align="center">
  <a href="../../releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/buttons/download-dark.svg"><img src="docs/readme/buttons/download-light.svg" height="40" alt="Download"></picture></a>
  <a href="../../issues/new"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/buttons/bug-dark.svg"><img src="docs/readme/buttons/bug-light.svg" height="40" alt="Report a bug"></picture></a>
</p>

str4tus runs a full OpenCode server on your Android phone. It unpacks Ubuntu 24.04 in proot (no root), starts `opencode serve` on the phone and gives it an app built for a touch screen. The agent writes and runs code, builds sites you can open right away, answers with charts and pictures, and can act on the phone itself. You don't need a computer, but you can connect to OpenCode on one too.

<p align="center">
  <img src="docs/readme/home.webp" width="24%" alt="Home with the cloud">
  <img src="docs/readme/chat-orchestra.webp" width="24%" alt="A big task: who worked on it and when">
  <img src="docs/readme/orchestra.webp" width="24%" alt="The orchestra: a conductor and its players">
  <img src="docs/readme/chat-game.webp" width="24%" alt="A game made in the chat">
</p>
<p align="center">
  <img src="docs/readme/chat-plot.webp" width="24%" alt="A reply with a graph">
  <img src="docs/readme/phone.webp" width="24%" alt="What the agent may do on the phone">
  <img src="docs/readme/menu.webp" width="24%" alt="The menu with chats">
  <img src="docs/readme/chess.webp" width="24%" alt="Chess with the cloud while the agent works">
</p>

```mermaid
flowchart TD

subgraph group_app_entry_and_runtime["App entry and runtime"]
  node_main_activity["Main activity<br/>[MainActivity.kt]"]
  node_navigation["Navigation<br/>[Nav.kt]"]
  node_runtime_controller["Runtime controller"]
  node_runtime_downloader["Runtime downloader<br/>[Downloader.kt]"]
  node_workspace_storage["Workspace storage<br/>[Storage.kt]"]
  node_server_service["Server service<br/>[ServerService.kt]"]
  node_opencode_api["OpenCode API<br/>[OpenCodeApi.kt]"]
end

subgraph group_chat["Chat"]
  node_home_screen["Home screen<br/>[HomeScreen.kt]"]
  node_chat_screen["Chat screen<br/>[ChatScreen.kt]"]
  node_message_composer["Message composer<br/>[Composer.kt]"]
  node_chat_state["Chat state<br/>[Chat.kt]"]
  node_chat_hub["Chat hub<br/>[ChatHub.kt]"]
  node_message_renderer["Message renderer<br/>[Messages.kt]"]
end

subgraph group_agent_capabilities["Agent capabilities"]
  node_agent_teams["Agent teams<br/>[Team.kt]"]
  node_github_integration["GitHub integration<br/>[GitHub.kt]"]
  node_web_search["Web search<br/>[Search.kt]"]
  node_agent_memory["Agent memory<br/>[Memory.kt]"]
  node_phone_bridge["Phone bridge<br/>[PhoneBridge.kt]"]
end

subgraph group_workspace_and_configuration["Workspace and configuration"]
  node_file_browser["File browser<br/>[Files.kt]"]
  node_custom_providers["Custom providers<br/>[CustomProviders.kt]"]
  node_mega_search["Mega search<br/>[MegaSearch.kt]"]
end

node_phone_user(("Phone user"))

node_phone_user -->|"opens app"| node_main_activity
node_main_activity -.->|"starts runtime"| node_runtime_controller
node_main_activity -.->|"opens navigation"| node_navigation
node_runtime_controller -->|"downloads runtime"| node_runtime_downloader
node_runtime_controller -->|"prepares workspace"| node_workspace_storage
node_runtime_controller -->|"starts server"| node_server_service
node_server_service -.->|"exposes OpenCode API"| node_opencode_api
node_home_screen -->|"creates session"| node_chat_hub
node_chat_screen -->|"sends chat"| node_chat_hub
node_message_composer -->|"composes message"| node_chat_state
node_chat_hub -->|"submits requests"| node_opencode_api
node_chat_hub -->|"coordinates agents"| node_agent_teams
node_chat_hub -->|"connects GitHub"| node_github_integration
node_opencode_api -.->|"streams replies"| node_message_renderer
node_message_renderer -->|"loads memory"| node_agent_memory
node_message_renderer -->|"searches web"| node_web_search
node_message_renderer -.->|"invokes phone tools"| node_phone_bridge
node_chat_screen -->|"opens files"| node_file_browser
node_custom_providers -.->|"configures providers"| node_opencode_api
node_mega_search -->|"searches sources"| node_web_search

click node_main_activity "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/MainActivity.kt"
click node_navigation "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/ui/Nav.kt"
click node_runtime_controller "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/runtime/RuntimeController.kt"
click node_runtime_downloader "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/runtime/Downloader.kt"
click node_workspace_storage "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/runtime/Storage.kt"
click node_server_service "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/runtime/ServerService.kt"
click node_opencode_api "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/api/OpenCodeApi.kt"
click node_home_screen "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/ui/screens/HomeScreen.kt"
click node_chat_screen "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/ui/screens/ChatScreen.kt"
click node_message_composer "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/ui/components/Composer.kt"
click node_chat_state "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/Chat.kt"
click node_chat_hub "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/ChatHub.kt"
click node_message_renderer "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/ui/screens/Messages.kt"
click node_agent_teams "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/Team.kt"
click node_github_integration "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/GitHub.kt"
click node_web_search "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/Search.kt"
click node_agent_memory "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/Memory.kt"
click node_phone_bridge "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/PhoneBridge.kt"
click node_file_browser "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/ui/components/Files.kt"
click node_custom_providers "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/CustomProviders.kt"
click node_mega_search "https://github.com/hakosworld-blip/str4tus/blob/main/app/src/main/java/app/str4tus/data/MegaSearch.kt"

classDef toneNeutral fill:#f8fafc,stroke:#334155,stroke-width:1.5px,color:#0f172a
classDef toneBlue fill:#dbeafe,stroke:#2563eb,stroke-width:1.5px,color:#172554
classDef toneAmber fill:#fef3c7,stroke:#d97706,stroke-width:1.5px,color:#78350f
classDef toneMint fill:#dcfce7,stroke:#16a34a,stroke-width:1.5px,color:#14532d
classDef toneRose fill:#ffe4e6,stroke:#e11d48,stroke-width:1.5px,color:#881337
classDef toneIndigo fill:#e0e7ff,stroke:#4f46e5,stroke-width:1.5px,color:#312e81
classDef toneTeal fill:#ccfbf1,stroke:#0f766e,stroke-width:1.5px,color:#134e4a
class node_main_activity,node_navigation,node_runtime_controller,node_runtime_downloader,node_workspace_storage,node_server_service,node_opencode_api,node_phone_user toneBlue
class node_home_screen,node_chat_screen,node_message_composer,node_chat_state,node_chat_hub,node_message_renderer toneAmber
class node_agent_teams,node_github_integration,node_web_search,node_agent_memory,node_phone_bridge toneMint
class node_file_browser,node_custom_providers,node_mega_search toneRose

## Download

| Where | What you get | File |
|---|---|---|
| Android 8+, arm64 | The full app with its own OpenCode server on the phone | `str4tus-mobile-<version>.apk` |
| Android, 32-bit (armv7) | Connects to OpenCode on a computer, no server on the phone | `str4tus-mobile-<version>-armv7.apk.zip` |

1. Download the APK from [Releases](../../releases/latest) and install it. Android asks to allow installs from this source.
2. On first launch the app downloads Ubuntu Base and OpenCode, so it needs internet and some free space.
3. Pick a model and start a chat. Later updates arrive inside the app.

## What it can do

**Chat like in Claude.** Replies type out smoothly, long ones split into cards at each heading (switch it in the chat's menu), and the agent's steps fold into one line you can open. When the agent asks something, a card pops up with numbered answers, your own answer by text or voice, and Skip.

**Charts and pictures.** Ask for a graph of your numbers or a drawing: line, bar and pie charts, math plots and SVG pictures are drawn right in the reply, with a small animation while they're being written.

**It uses the phone.** With the free Shizuku app the agent can run commands with the rights of ADB, read the screen and tap in other apps. Off by default; you allow every command that changes something, and the screen for one task at a time. If you don't want the questions, there is a switch for that. Your downloads, photos and documents can be opened to it too, with Android's own permission.

**Pictures.** Ask for a photo, a logo or a wallpaper: Pollinations draws them for free, or your own Google, OpenAI or OpenRouter key does.

**Artifacts.** Files the agent writes collect in one place. Pages and pictures run as soon as you open them; the code, full screen, the browser, Share and Downloads are in the menu. Sites the agent builds open in a live preview that reloads on every edit.

**An orchestra of agents.** str4tus conducts and the players work side by side: one looks around, one builds, one checks. Give each a name, a role and a model, or let it pick them. The score in the chat shows who worked, when and for how long.

**Review what changed.** Every command, diff and thought is one tap away, command output shows while it runs, and after a task you keep or undo each edited file.

**Skills and commands.** Type `/` to pick a skill. Skills are ordinary `SKILL.md` folders, so the ones from Claude or ChatGPT import as they are, and the agent can write new ones.

**GitHub.** Sign in once with a device code. The agent can clone, commit, push and open pull requests as you, with your name and noreply email and no AI attribution.

**Phone tools.** Notifications, reminders, alarms, clipboard, camera, location, Downloads and Share, through an MCP server the app gives the agent. Each tool can be turned off.

**Any model.** OpenCode Zen and Go, the free models, GitHub Copilot, a key for any provider OpenCode supports, or your own server: Ollama, vLLM, LM Studio or anything that speaks the OpenAI or Anthropic API.

**Usage at a glance.** The 5-hour, weekly and monthly limits, and what fills the context window, from one ring in the top bar.

**Long tasks.** If Android stops the server in the middle of a task, the chat offers to continue, or the task continues by itself when the server is back. Progress can show on the lock screen with Allow and Deny right there.

**Your computer.** Scan a QR code to connect to OpenCode on your computer; chats and memory move between the phone and the computer on the same network.

**Memory.** The agent keeps what it learns about you in markdown files, sorted by topic, and you see and edit all of it.

**The cloud.** A small pixel cloud lives in the app: it acts out what the agent is doing, reacts to taps and petting, dresses up for holidays and has its own room with games. The new look is calm and paper-colored in light and dark; the old night sky with pixel clouds is still in Settings, along with other looks.

**Languages.** English, Russian, Brazilian Portuguese, Indonesian and Simplified Chinese. For any other, open Settings, Language and tap "Didn't find your language? Make it yourself": the agent translates the app in a chat, and the language appears in the list.

## How it works

- `runtime/` downloads and unpacks the rootfs and OpenCode and runs them through proot (from Termux, shipped as `libproot.so` in `jniLibs`). `ServerService` is a foreground service that keeps the server alive.
- `api/` is a REST and SSE client for OpenCode 1.x.
- `data/` holds chat state, the model catalog, usage, memory, skills, GitHub sign-in, the phone MCP server (`PhoneBridge`), translations, backup and updates.
- `ui/` is the Compose app. Looks live in `ui/theme/Looks.kt`, the chart and picture blocks in `ui/components/RichBlocks.kt`.
- `tools/connect-qr.sh` starts OpenCode on a computer and prints the QR code for the app.
- `tools/promo/` has the scripts for the promo videos and banners.

OpenCode is pinned to 1.19.6 (`RuntimeController.OC_VERSION`), the version the app is tested against.

`targetSdk` is 28 on purpose: from 29 on, Android doesn't allow running binaries from the app's data folder, and proot needs that (Termux does the same). That is also why the app ships as an APK and not through Google Play.

## Build

```
./gradlew :app:assembleDebug
```

JDK 21 is required. Release builds are made by GitHub Actions when a `v*` tag is pushed (`.github/workflows/release.yml`).

## Contributing

Bugs and ideas go to [Issues](../../issues). Translations live in `app/src/main/assets/i18n/` as plain tab-separated files, one per language, so fixing a line is a small pull request. New built-in languages are not added, because the app can make them itself.

This is a beta and there are bugs. It's mostly tested on a Pixel; reports from other phones help a lot.

## License

str4tus is free software under the GNU GPL, version 3 or later (see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md)). You can use, change and share it; if you share your own version, its source has to be open under the same license. Versions up to v0.0.4 beta-3 came out under MIT.

str4tus is a fork of the original project by mistqkw and contributors; the upstream copyright, name and license notices are kept in [NOTICE.md](NOTICE.md). str4tus is an unofficial client and is not affiliated with the OpenCode developers. "OpenCode" is the name of their project (MIT). The app includes proot and libtalloc from Termux (GPL-2.0 / LGPL-3.0), whose sources are in the Termux project, and downloads Ubuntu Base 24.04 and OpenCode on first launch; those keep their own licenses. Provider icons come from [@lobehub/icons](https://github.com/lobehub/lobe-icons) (MIT); the logos belong to their owners. Fonts: [typ0](https://github.com/mistqkw/typ0), Source Serif 4 and JetBrains Mono, all SIL OFL 1.1.
