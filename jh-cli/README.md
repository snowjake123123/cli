# jiufire —— 久火 ERP 命令行

让 Claude Code、Codex、WorkBuddy 等 AI 助手通过命令行安全地查询与建档。写操作由服务端强制“预览 → 用户确认 → 写入”，全部操作可在 ERP「系统设置 → 安全设置 → 令牌管理」的指令记录中审计。

## 安装与配置

jiufire 给 AI 助手（Agent）使用，用户不需要自己敲命令：

1. 在久火 ERP 右上角头像菜单 →「我的令牌」生成令牌。令牌按组织生成、只能在生成它的组织使用，在几个组织用就各生成一个。
2. 打开「安装到 Agent」页签，选择令牌，点「复制提示词」。
3. 把提示词发给自己的 Agent（Claude Code、Codex、WorkBuddy、AccioWork、Zcode、Qoder、Kimi 等能在本机执行命令的助手），由 Agent 判断系统、安装、写配置、装技能并自检。

提示词里 Agent 执行的命令：

```bash
# macOS / Linux
curl -fsSL https://erp.jiufire.com/agent-cli/install.sh | sh
# Windows（PowerShell）
powershell -NoProfile -ExecutionPolicy Bypass -Command "irm https://erp.jiufire.com/agent-cli/install.ps1 | iex"

jiufire config set base_url https://<久火地址>
jiufire config add-token <令牌>   # 每个组织的令牌各执行一次，本机同时保存
jiufire config set agent_name "Claude Code"   # 只能选：Claude Code、Codex、WorkBuddy、AccioWork、Zcode、Qoder、Kimi、MiniMax、千问、Other
jiufire skill install            # 安装全部技能（基础 + 场景）；其他助手 --dir <技能根目录>
jiufire skill show               # 不支持技能目录的助手：读取全部技能全文；--name 只看一个
jiufire doctor
```

配置保存在 `~/.jiufire/config.yaml`（0600），令牌按组织保存在 `tokens` 下（`add-token` 自动识别所属组织，同一用户在同一组织一台电脑只能装一个，已有有效令牌时不保存，要更换先在网页销毁旧令牌；其他组织保留；失效令牌自动移除，`remove-token <组织ID>` 手动移除）；也可以用环境变量 `JIUFIRE_BASE_URL`、`JIUFIRE_API_TOKEN`（单个令牌，只能用于它所属的组织）；多个账号或环境用 `--profile` / `jiufire config use`。

组织不保存在本地（0.4.0 起）：每条业务命令用 `--org-id <组织ID>` 指定，CLI 自动选用该组织的令牌，本机已有令牌的组织见 `jiufire org list`；0.4.0 以前保存的单个 `api_token` 首次使用时按服务端绑定的组织自动迁入；输出的 `org` 字段是本次数据所属组织。业务命令还要用 `--prompt` 带上触发命令的用户原话（最多 300 字），用 `--agent` 带上 AI 助手名称（业务命令必填，优先于配置，多个助手共用一台电脑时据此区分），记入「令牌管理 → 指令记录」。旧版写入的 `org_id` 与环境变量 `JIUFIRE_ORG_ID` 不再读取，但配置文件原样保留，降级回 0.3.x 仍可用。

发布站需要放置 `install.sh`、`install.ps1` 和 `releases/<版本>/`（各平台安装包与 `checksums.txt`）、`releases/latest.txt`。

## 命令

`org`、`meta`、`customer`、`product`、`supplier`、`mail`、`config`、`doctor`、`skill install`、`upgrade`、`version`。每个命令 `--help` 均有示例。

输出：stdout 为 JSON 信封，`--output table` 输出表格；提示写 stderr。退出码见 `internal/skill/assets/jiufire-erp/SKILL.md`。

## 开发

```bash
make test vet build
```

## 打包发布

```bash
make package VERSION=0.2.3     # 等同 scripts/package.sh 0.2.3
```

在 `dist/oss/apps/agent-cli/` 生成与 OSS 一致的目录（安装脚本、`releases/latest.txt`、`releases/<版本>/` 安装包与 `checksums.txt`）。把 `dist/oss/apps` 上传到 OSS Bucket 根：先传版本目录，最后覆盖 `latest.txt`；已发布的版本目录不要覆盖。服务端 5 分钟内读到新版本，已装用户执行 `jiufire upgrade` 即可升级。

服务端契约见 huake-erp `project-doc/AI-Agent-CLI/TDD/`。
