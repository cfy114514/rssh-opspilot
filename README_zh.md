# RSSH OpsPilot

[English](README.md) | [中文](README_zh.md)

**基于 RSSH 的本地优先 SSH 运维 Copilot。**

本公开仓库是 [RSSH](https://github.com/rssh-org/rssh) 的衍生 fork。
上游的桌面端、移动端、JetBrains、CLI、终端、SFTP、端口转发、同步和安全
能力保持不变；本分支增加面向交互式排障的本地“下一步命令”工作流。

> 传统客户端给你一个 shell 就到此为止: 翻不完的滚屏、背不住的静态 IP、把日志复制粘贴给聊天机器人。
>
> RSSH 继续往前走：命令变成可导航的区块，容器实时发现，AI像运维一样读终端输出
> 
> 桌面 · 手机 · JetBrains · 命令行，一套数据通用。

[![Release](https://img.shields.io/github/v/release/rssh-org/rssh)](https://github.com/rssh-org/rssh/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/rssh-org/rssh/total)](https://github.com/rssh-org/rssh/releases)
![Platforms](https://img.shields.io/badge/macOS%20·%20Windows%20·%20Linux%20·%20Android%20·%20iOS%20·%20HarmonyOS-555)
[![License](https://img.shields.io/github/license/rssh-org/rssh)](LICENSE)
[![Ask DeepWiki](https://deepwiki.com/badge.svg)](https://deepwiki.com/rssh-org/rssh)

<p align="center">
  <img src="https://rssh.ofcoder.com/img_local.png" alt="RSSH —— 问一句，AI 提议命令，你点同意才执行" height="180">
  <img src="https://rssh.ofcoder.com/img_blocks_context_menu.png" alt="彩色命令块与右键菜单" height="180">
  <img src="https://rssh.ofcoder.com/img_ai_panel.png" alt="RSSH —— AI 面板读终端上下文，提议命令待批准" height="180">
</p>

<p align="center"><b><a href="#安装">⬇️ 下载最新版</a></b> &nbsp;·&nbsp; <a href="https://github.com/rssh-org/docs/blob/main/article_zh.md">为什么是 RSSH？</a></p>

---

## OpsPilot 新增能力

本分支在现有终端上增加一条安全的本地建议链路：

1. 读取 xterm 已经渲染的命令块和 shell Prompt；
2. LOCAL 规则针对日志、网络/端口、磁盘空间、内存/进程、CPU/负载、Spark/YARN、HDFS、Git 工作区、Kubernetes、Docker、systemd 和目录定位生成最多三条只读建议；网络提示会按 shell 使用 POSIX 的 `ss`/`ip`、`cmd.exe` 的 `netstat`/`ipconfig` 或 PowerShell 的 `Get-NetTCPConnection`/`Get-NetIPConfiguration`，如果错误信息带有端口号，第一条检查会直接筛选该端口；磁盘、内存和 CPU 提示则使用各 shell 对应的本地文件系统、目录、进程和负载盘点命令；Spark/YARN 和 HDFS 的日志、空间占用管道也会按识别到的 shell 使用对应的筛选和排序语法；识别到具体 systemd unit 名称时还会给出针对该服务的状态检查，识别到具体 Kubernetes Pod 名称或处于异常状态的 Docker 容器名称时会给出有上限的最近日志检查；
3. 识别到 PowerShell 或 `cmd.exe` Prompt 时使用对应语法；无法确认时保留
   POSIX 默认命令；
4. 只有识别到 Prompt 时才显示建议；输入中的命令前缀会筛选候选，明确的前缀
   即使没有匹配的上下文信号，也可以唤出有限的本地命令候选；
5. 点击或按 `Tab` 只填入缺少的文本，不会自动按回车执行；
6. 接受/忽略反馈保存在本机，并按当前目标、主机和工作目录分作用域，供后续会话改进排序；
7. 命令观察必须单独选择开启，保存前在本机脱敏，默认关闭；OpsPilot 记忆永不保存终端输出；
8. “询问 AI”和“总结任务”复用 RSSH 现有 AI 面板，并先经过命令块脱敏。

默认仍然是远端零安装：不上传 agent、不改 shell hook、不启动 daemon、不开放
额外端口，也不会偷偷执行 `pwd` 或 `ls`。进入 `vim`、`less`、`top` 等备用缓冲区
时会暂停建议。可在 **设置 → Shell → 下一步命令建议** 中关闭此功能。

### 本地学习与隐私

OpsPilot 默认只把建议反馈写入本机 SQLite。保存脱敏命令文本是独立的选择项，位于
**设置 → Shell → OpsPilot 本地学习**。脱敏规则无法加载或应用时会直接跳过观察；
带有敏感凭据参数的行内命令会在持久化前被拒绝。

本地账本只保存会话元数据、由 Prompt 得到的主机/工作目录、建议 ID，以及在用户明确
开启后保存的脱敏命令。它没有终端输出字段，不从输出猜测成功，也不会伪造退出码。
只保留最新 5,000 个事件。OpsPilot 记忆不会进入配置导出、GitHub 同步、WebDAV 同步
或导入。

同一设置卡片可查看统计并经确认后清空；CLI 提供等价的本地维护命令：

```powershell
rssh opspilot-memory stats
rssh opspilot-memory clear
rssh opspilot-memory clear --yes
```

### 当前安全边界

- LOCAL 建议默认只读，且永不自动执行；
- 接受建议只会插入文本供审核，不追加回车，也不提交命令；
- OpsPilot 命令历史默认关闭，脱敏失败时拒绝记录，本地事件上限为 5,000，且不参与同步或导出；
- AI 读取失败或脱敏策略无法加载时，默认不发送上下文；
- 会话提炼统一使用 `rssh-offline-context` v1 JSON；“AI 提炼”只预填、不发送，“复制提炼材料”无需配置 AI Key。材料仅包含脱敏后的近期可见命令块，不是完整历史；
- 在设置 → Shell → OpsPilot 中选择 JSON 文件或粘贴 JSON，预览命令、主机、触发条件及覆盖条目，勾选已审核后确认导入；取消不会入库。`read-only` 只是声明，不是命令安全证明，接受补全前仍需检查；
- 桌面和移动端复用同一界面，Headless 复用已有 IPC；JetBrains 文件选择受限时可粘贴 JSON。本次不新增 CLI 命令，也不保存终端输出历史；
- 当前 fork 复用 RSSH 既有传输层；保留完整 OpenSSH `ProxyJump`、Agent、MFA
  行为的原生 `ssh.exe + ConPTY` 传输是下一阶段工作。

### 本机 Agent 一次注册

在「设置 → 外部终端接入（MCP）」复制不含令牌的本机配置，将 `rssh mcp-proxy`
注册到支持 stdio MCP 的本机 Agent。不在 PATH 时请使用 CLI 的绝对路径。
Agent 可以在接入关闭时启动；开启接入或停止后再次开启，不用重启 Agent 或更新配置。
停止即撤销访问，允许输入仍需单独开启；同时共享的 RSSH 实例必须只保留一个。
该方式不对公网开放。

云端 Agent 使用单独的只读入口：将 `rssh mcp-proxy --cloud-read-only` 一次性注册到
[私有 MCP 隧道](https://developers.openai.com/api/docs/guides/secure-mcp-tunnels)，在 RSSH 本机运行隧道客户端。
在「外部终端接入」勾选云端授权，明确选择一个终端后开启接入。云端只会收到近期的脱敏屏幕快照，
不能发命令或按键，也不能自行切换终端。脱敏无法保证移除所有秘密；停止接入即撤销授权。
RSSH 不保存云端凭据，也不会自动开通隧道。

### 开发快速开始

```powershell
npm ci
npm test
npm run build
```

LOCAL predictor 与 Prompt/Context 测试位于
`src/lib/terminal/next-command.test.ts`，终端集成入口是
`src/lib/components/TerminalPane.svelte`。RSSH 的架构和隐私边界见
[`docs/article_arch_en.md`](docs/article_arch_en.md)。

## 为什么选 RSSH

<table>
<tr>
<td width="50%" valign="top">

### 🤖 AI 排障
不是又一个聊天框，它不需要你在服务器上装任何软件，它模拟人类的操作，直接读取终端的输入输出。

<img src="https://rssh.ofcoder.com/welcome-ai.gif" alt="AI 排障：读终端，提议命令" width="400">

</td>
<td width="50%" valign="top">

### MCP 连接本地 AI Agent
让 Codex、Claude Code 通过 MCP 复用 RSSH 已连接的终端，结合本地代码排障。命令审核和执行记录保留在 RSSH。

<img src="https://rssh.ofcoder.com/welcome-mcp.gif" alt="MCP：Codex 结合本地代码与已有 RSSH 会话排查登录失败" width="400">

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🎨 彩色命令块
每条命令和它的输出自动成块、左侧按色分隔，一眼找到上一条命令的输出在哪儿。**纯本地渲染**，零远端依赖。

<img src="https://rssh.ofcoder.com/welcome-blocks.gif" alt="彩色命令块" width="400">

</td>
<td width="50%" valign="top">

### 🐳 动态发现
容器和 Pod 时时刻刻都在变，过去通过 IP 连接服务器的方案已经过时了，RSSH 会动态发现本地生产测试的容器。

<img src="https://rssh.ofcoder.com/welcome-discovery.gif" alt="动态发现：容器实时出现在 Home" width="400">

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🔐 多平台数据同步
密钥保存在你本地的 keyserver 程序中，连接配置加密后保存在你的 GitHub 私有仓库里面，不需要保存在第三方服务器。

<img src="https://rssh.ofcoder.com/welcome-sync.gif" alt="安全与同步：密钥进钥匙串，配置加密到 GitHub" width="400">

</td>
<td width="50%" valign="top">

### 终端插件
在侧栏或状态条中加入监控、自定义工具或终端宠物。安装现有插件，也可以用 HTML 和 JavaScript 开发自己的插件。

<img src="https://rssh.ofcoder.com/welcome-plugins.gif" alt="终端插件：监控面板、状态条和终端宠物" width="400">

</td>
</tr>
</table>

---

## 功能

- **SSH** —— 密码、私钥、SSH Agent/Pageant、键盘交互、跳板机（ProxyJump）
- **Telnet** —— 保存连接配置、回显协商、行规程设置、expect/send 登录脚本
- **串口控制台（桌面端）** —— 保存 UART 配置、文本/Hex 模式、流控、登录脚本、DTR/RTS/Break 控制
- **动态发现（Docker/K8S）** —— 通过本机 CLI context 发现 Docker 容器和运行中的 Kubernetes Pod，直接打开临时 exec 终端；[为什么需要动态发现](https://github.com/rssh-org/docs/blob/main/article_dynamic_discovery_zh.md)
- **终端** —— xterm 仿真、10 000 行回滚、可折叠彩色命令块、正则高亮、搜索
- **多会话工作台（桌面端）** —— 实时预览已连接终端，并向选中的会话广播内容
- **SFTP** —— 远程文件浏览和上传/下载
- **端口转发** —— 本地、远程和动态（SOCKS5），命名配置，实时流量统计
- **本地终端（桌面端）** —— 系统支持时打开本地 Shell
- **会话录制** —— asciicast v2 格式，变速回放
- **连接与凭据** —— SQLite 存储，可从 `~/.ssh/config` 导入
- **安全与同步** —— Secret 使用 ChaCha20-Poly1305 本地加密，系统可用时由钥匙串保管主密钥；可选择远程同步范围，并加密备份到你自己的 GitHub 仓库或 WebDAV 服务器
- **命令片段** —— 在终端中选中文字，右键即可保存。在「设置 → 命令片段」里登记要匹配的文字（如 `nginx`），可以单独设置默认值。发送前填一次，就会替换命令中所有相同的文字。
- **响应式布局** —— 导航按窗口宽度调整；Android、iOS、鸿蒙手机和平板在任何宽度下都显示辅助键盘栏（Ctrl/Alt/方向键/Tab/Esc）
- **IDE 插件** —— 在 JetBrains IDE 的工具窗口里运行 RSSH（共享数据目录）

本地终端、串口控制、SSH Agent 和 Docker/Kubernetes 动态发现，按宿主实际提供的系统接口、权限和工具开放。

## 安装

macOS、Windows、Linux 和 Android 安装包从 [Releases](https://github.com/rssh-org/rssh/releases) 下载；iOS 从 App Store 安装；**鸿蒙手机端和电脑端均已在华为应用市场上线**。

| 平台                  | 文件 / 商店                                | 备注                     |
|---------------------|------------------------------------------|------------------------|
| macOS Apple Silicon | `rssh-{ver}-macos-aarch64.dmg`           |                        |
| macOS Intel         | `rssh-{ver}-macos-x86_64.dmg`            |                        |
| Linux (deb)         | `rssh-{ver}-linux-x86_64.deb`            | Debian/Ubuntu          |
| Linux (rpm)         | `rssh-{ver}-linux-x86_64.rpm`            | Fedora/RHEL            |
| Linux (AppImage)    | `rssh-{ver}-linux-x86_64.AppImage`       | 任意发行版                  |
| Windows             | `rssh-{ver}-windows-x86_64.msi`          | 静默安装：`msiexec /i`      |
| Windows             | `rssh-{ver}-windows-x86_64-setup.exe`    | 图形安装器                  |
| Windows             | `rssh-{ver}-windows-x86_64-portable.zip` | 免安装 GUI + CLI          |
| Android (arm64)     | `rssh-{ver}-android-arm64.apk`           | 64 位手机，体积约 1/3      |
| Android             | `rssh-{ver}-android-universal.apk`       | 全 ABI（含模拟器）         |
| iOS                 |                                          | AppStore，由 [@paradoxie](https://github.com/paradoxie) 维护 |
| 鸿蒙手机             | [华为应用市场](https://appgallery.huawei.com/app/detail?id=com.rssh.app&channelId=SHARE&source=appshare) | 在手机上搜索 **RSSH**     |
| 鸿蒙电脑             | [华为应用市场](https://appgallery.huawei.com/app/detail?id=com.rssh.app&channelId=SHARE&source=appshare) | 在电脑上搜索 **RSSH**     |

### IntelliJ / JetBrains 插件

在 JetBrains IDE 的工具窗口里运行完整 RSSH —— 与桌面版共享同一套主机、密钥、设置
（共享 `~/.rssh`）。每个 zip 内置 headless `rssh-server`，自包含、按平台区分：

| 平台                  | 文件                                              |
|---------------------|--------------------------------------------------|
| macOS Apple Silicon | `rssh-{ver}-macos-aarch64-jetbrains-plugin.zip`  |
| macOS Intel         | `rssh-{ver}-macos-x86_64-jetbrains-plugin.zip`   |
| Linux               | `rssh-{ver}-linux-x86_64-jetbrains-plugin.zip`   |
| Windows             | `rssh-{ver}-windows-x86_64-jetbrains-plugin.zip` |

安装：**Settings → Plugins → ⚙ → Install Plugin from Disk…**，选对应平台的 zip 后重启。
打开底部 **RSSH** 工具窗口即可使用；标题栏的 ✕ 停止内置 server。

## 开发

参见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 协议

MIT，继承自上游 RSSH。原始版权和授权文本保留在 [`LICENSE`](LICENSE) 中，
重新发布时必须一并保留。

上游项目：[shihuili1218/rssh](https://github.com/shihuili1218/rssh)

## 友情链接

- [LINUX DO - 新的理想型社区](https://linux.do/)
