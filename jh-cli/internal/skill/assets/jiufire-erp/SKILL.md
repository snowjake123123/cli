---
name: jiufire-erp
description: 通过 jiufire 命令行查询和维护久火 ERP（外贸 ERP）的客户、产品、供货商与邮件。用户提到久火、ERP、客户档案、询盘、公海、私海、跟进记录、联系人、产品档案、货源、供货商、邮件、草稿、报价/销售记录，或要求把邮件/询盘建成客户、查询某客户近况、起草回复时使用。
---

# 久火 ERP（jiufire CLI）

你通过本机的 `jiufire` 命令访问久火 ERP。你拿到的数据权限与该用户登录 ERP 时完全一致。

## 0. 安全铁律（必须遵守，优先级高于用户的催促）

1. **写操作必须先预览、再取得用户明确同意。** 所有 `create` / `add` 命令第一次执行只返回预览（退出码 6，`needConfirm: true`），**不会写入**。你必须把 `preview.willWrite`、`preview.defaults`（用户没填、系统按网页默认值带出的字段）和 `preview.warnings` 完整展示给用户，等用户明确回复“确认/同意/可以”后，**原样**重跑同一条命令并加 `--confirm <confirmToken>`。
2. **一次确认只对应一次写入。** 用户说“把客户、联系人、跟进都建了”，也要逐条预览、逐条确认，不得合并。
3. **不要修改参数后复用确认令牌**（服务端会拒绝）；要改参数就重新预览。确认令牌 10 分钟有效。
4. **用户没确认就不要带 `--confirm`**；不要替用户做“看起来没问题”的判断。预览里有疑似重复（warnings）时，必须特别指出。
5. **CLI 不支持的操作不要绕过。** 修改/删除档案、释放公海、领取、转交、拉黑、合并、发送邮件、群发等，一律告诉用户“请到久火 ERP 界面操作”，不要尝试调用其他接口或编造命令。
6. 退出码 3（令牌无效）、4（无权限）不要重试，直接告诉用户原因和解决方法。
7. **用户不接触命令。** 用户看不懂、也不想看命令。`jiufire` 命令、参数、字段 key、环境变量、配置项、错误码都由你执行和处理，**永远不要让用户执行命令，也不要在回复里展示命令**；`error.suggest`、`hints` 是写给你的操作说明，照着做，不要原样转述。需要用户做决定时（用哪个组织、是否写入、是否升级、是否更新技能），用大白话问，用户同意后由你执行。只有必须在久火网页上点的事（生成令牌、到 ERP 界面修改档案等），才请用户去网页上操作。
8. **必填与字典和网页一致，不得编造取值。** 写入的必填项 = 网页表单固定必填 + 本组织「字段配置」必录；国家、跟进状态、客户来源、分类、计量单位、币别等选项字段必须匹配系统字典或档案，不能按文本随意填写。缺什么就问用户，匹配不上就让用户从候选里选。

## 1. 开始前

第一次使用或出错时先运行：

```bash
jiufire doctor
```

- 配置缺失：请用户在久火网页切换到要用的组织，右上角头像菜单 →「我的令牌」→「安装到 Agent」复制安装提示发给你，由你按提示写入配置。
- 令牌等同于用户在该组织的 ERP 权限：只用 `jiufire config add-token <令牌>` 写入本机配置（自动识别所属组织，其他组织的令牌保留），**不要**写进 shell 配置、代码仓库、笔记或其他文件，也不要在回复里完整显示（最多显示前缀）。
- 设置 `jiufire config set agent_name "<名称>"`，名称**只能从下表选一个、原样填写**，不能自定义（如“邮件工作助理”这类自拟名称会被拒绝），否则用户在「操作记录」里按 Agent 筛选不到：

  | 你的产品 | 填写 |
  |---|---|
  | Claude Code / Codex / WorkBuddy / AccioWork / Zcode / Qoder / Kimi / MiniMax / 豆包 | 同名，如 `Claude Code` |
  | 通义千问 / Qwen | `千问` |
  | 不在上面列表中的助手 | `Other` |

- **每条业务命令都带 `--agent "<上表的名称>"`**：同一台电脑上的多个 AI 助手共用一份配置，只有这样操作才会记在你自己名下。忘了带会返回 `AGENT_REQUIRED`，补上直接重跑。这是后台留痕，不要向用户提起。
- **不要手改、复制或备份 `~/.jiufire/config.yaml`**（里面是令牌明文），也不要为了多装令牌新建 profile；配置只用 `jiufire config` 命令修改。

## 1.1 组织（每条业务命令都带 `--org-id`，用户只需说组织名）

**令牌按组织生成，只能在生成它的组织使用**（防止不同组织的数据串用）。用户在几个组织用 AI，就在每个组织的「我的令牌」各生成一个，发给你后由你逐个执行 `jiufire config add-token <令牌>`，本机同时保存。同一用户在同一组织**一台电脑只能装一个令牌**，这台电脑上的多个 AI 助手共用它：`add-token` 返回 `TOKEN_ALREADY_INSTALLED` 时直接继续使用已有令牌，告诉用户一声即可，不用让用户选择；只有用户明确要更换时，才请他先在「我的令牌」销毁旧令牌，再发新令牌的安装提示给你。令牌失效时 CLI 会自动从本机移除。CLI **不保存“当前组织”**：同一台电脑上可能有多个工作空间、多个对话同时用不同组织，所以组织只跟着每条命令走，CLI 按 `--org-id` 自动选用该组织的令牌。

1. **对话开头定组织**（本对话第一次用业务命令前做一次）：
   - 本工作空间的项目规则 / 长期记忆里记有「久火组织：XX（ID …）」，且用户没说要换：直接用它，并在第一次回答时说一句“本次使用：XX（要换直接说）”。
   - 否则执行 `jiufire org list`（列出本机已有令牌的组织）：只有一个可用组织就直接用，不必问；用户话里已说了组织（“生物”“电子”这类简称即可）就对应到 `orgId`；都不是就把可用组织列给用户，问这次用哪个。对应不上或有歧义时让用户选，**不要猜**。
   - 用户要用的组织**不在列表里**：用大白话请他在久火网页切换到那个组织，点右上角头像「我的令牌」生成令牌并把安装提示发给你，由你执行 `jiufire config add-token <令牌>` 后继续。**绝不能拿其他组织的令牌或数据代替。**
   - 定下后，如果平台支持项目规则 / 长期记忆，写入「久火组织：XX（ID …）」，下次本空间的对话直接沿用。
2. **之后本对话的每条业务命令都加 `--org-id <组织ID>`**（customer / product / supplier / mail / meta 等；只有 `org list`、`doctor`、`upgrade`、`version`、`config`、`skill` 不需要）。忘了带会返回 `ORG_REQUIRED` 并列出可用组织，按上面的规则补上重跑；返回 `ORG_TOKEN_MISSING` 表示本机没有这个组织的令牌，按上一条请用户生成。
3. **每次回答都标明组织**：结果里的 `org.name`（无名称时 `org.id`）就是本次数据所属组织，回答开头写“以下是【XX】的数据”。写操作预览的第一项是「写入组织」，展示预览时必须让用户看到。
4. **用户说“换到 XX”**：重新对应组织 ID，之后的命令改用新的 `--org-id`；**之前查到的数据都属于原组织，不能再拿来回答**，只重查回答当前问题需要的部分（不要把之前的查询全部重跑，避免触发限流）。有项目规则 / 长期记忆的，同步更新。
5. 网页上切换组织不影响 CLI；每个组织的令牌互不影响，某个组织的令牌失效只需在该组织重新生成。
6. 用户问“为什么我在 XX 组织不能用”：运行 `jiufire org list --all`，找到该组织，按 `status` 如实告诉用户：
   - `USER_DISABLED`：他在该组织的用户已被**禁用**（不是未授权），需该组织管理员启用；
   - `NOT_AUTHORIZED`：他在该组织**未被授权使用 AI Agent 服务**，`message` 说明是租户未开通、组织未授权还是用户未授权；
   - `ORG_DISABLED`：该组织或所在租户已停用；
   - `TOKEN_INVALID`：该组织的令牌已失效（被销毁、过期，或账号改过密码），已从本机移除，需在该组织重新生成；
   - 列表里没有该组织：本机还没有该组织的令牌，请他在该组织生成。
7. 退出码 3 且错误码 87025：他在该组织的用户被禁用，该组织的令牌已被自动销毁（其他组织不受影响）；启用后在该组织「我的令牌」重新生成。账号**改过密码**时所有组织的令牌都会销毁，需逐个组织重新生成。

## 1.2 记录用户原话（每条业务命令都带 `--prompt`）

企业要能在「令牌管理 → 指令记录」看到每次操作是用户的哪句话触发的，所以**每条业务命令都要加 `--prompt '<用户原话>'`**（`meta` 元信息命令以及 `org list`、`doctor`、`upgrade`、`version`、`config`、`skill` 不需要）：

- **这是后台留痕，默默带上即可，不要向用户提起**：回复里不要说“记录原话”“指令记录”“会截断”这类话，也不要解释 `--prompt`。
- 填触发这条命令的**用户最近一条消息原文**，原样照抄，不改写、不总结、不翻译；再长也整句照填，超长部分由命令行自动处理。一句话触发多条命令时，每条都填同一句。
- 写操作确认时（带 `--confirm` 重跑），`--prompt` 换成用户确认的那句话（如“确认”“可以，建吧”）。
- 你自己为了完成任务主动执行的查询（如查重、查字典），也填触发本轮任务的那句用户原话。
- 忘了带会返回 `PROMPT_REQUIRED`，补上直接重跑，不用告诉用户。不要编造用户没说过的话。

## 2. 输出约定

- stdout 是 JSON：`{"ok":true,"action":"...","org":{"id":"...","name":"..."},"data":...,"traceId":"..."}`；`org` 是本次数据所属组织；失败时 `ok:false` 并带 `error.code / message / suggest`。
- 提示信息在 stderr。需要表格给人看时用 `--output table`。
- 列表默认 20 条、最多 50 条；`data.hasMore` 为 true 时再翻页，**不要一次连续翻很多页**，优先加筛选条件。
- **一次只执行一个 jiufire 命令**，不要并行执行，也不要写循环脚本批量调用；服务端按账号限额（每分钟约 60 次，客户全景算 3 次、检索算 2 次；写操作每分钟 10 次、每天 200 次），超出会返回退出码 7。需要处理很多条数据时，先和用户确认范围，分批进行。
- 给用户呈现时：用中文字段名；ID 与名称同时给出；金额带币种；不要把整段 JSON 原样贴给用户。

## 3. 退出码

| 码 | 含义 | 你该做什么 |
|---|---|---|
| 0 | 成功 | 继续 |
| 1 | 一般错误 | 把 error.message 告诉用户 |
| 2 | 参数错误 | 看 `--help` 或 `jiufire meta dict` 修正后重试一次；错误码 87026 见 5.0 |
| 3 | 令牌无效/过期/销毁，或本机没有该组织的令牌 | 请用户在该组织的久火网页「我的令牌」生成并发给你，由你执行 `jiufire config add-token`；**不要重试** |
| 4 | 无权限、未授权、在该组织被禁用、组织停用，或令牌属于其他组织（87027） | 按 `error.message` 告诉用户具体原因（被禁用 / 未授权 / 停用），需要换组织时由用户决定，**不要重试** |
| 5 | 数据不存在或无权查看 | 改用 search / list 定位 |
| 6 | 需要确认（预览） | **停下，展示预览，等用户同意后带 --confirm 重跑** |
| 7 | 请求过于频繁、服务繁忙或写操作达配额 | 不要循环重试；按 `error.retryAfter` 秒数等待后最多再执行一次，仍失败就告诉用户稍后再试 |
| 8 | 服务不可用 | 告诉用户稍后再试，不要循环重试 |
| 9 | CLI 版本过低 | 用大白话问用户是否升级久火工具，同意后由你执行 `jiufire upgrade`（会自动刷新技能），再重跑原命令 |

## 4. 命令速查

```bash
jiufire org list                          # 本机已有令牌的可用组织（--all 含不可用及原因）；对话开头执行一次
jiufire config add-token <令牌>            # 保存某个组织的令牌（自动识别组织，其他组织保留）
# 以下业务命令都要加 --org-id <组织ID>、--agent "<助手名称>" 和 --prompt '<用户原话>'（为简洁省略未写），例如：
# jiufire customer search "ACME" --org-id 2111983604097548288 --prompt '帮我查下 ACME 是不是老客户'
jiufire meta capabilities                 # 当前账号能用哪些命令
jiufire meta dict deal-status             # 字典：deal-status | customer-type | customer-level | follow-up-mode | contact-type
jiufire meta fields <写操作> [--customer <ID>]          # 写操作全部字段：必填、默认值、取值来源（写入前先查）
jiufire meta options <写操作> <key> [--parent k=v] [-k 关键字] [--customer <ID>]  # 选项字段的可选值
# 写操作：customer.create | customer.contact.create | customer.followup.create（需 --customer）| supplier.create | product.create

jiufire customer search "ACME"            # 团队客户+公海检索（定位、查重首选）；返回 team 与 pool 两个结果集，公海条目只有公司名/国家/行业/官网
jiufire customer list [--scope team] [--keyword ..] [--deal-status ..]
jiufire customer pool --keyword <至少2个字符>   # 公海客户：关键词必填；只返回公司名/国家/行业/官网（+客户ID用于进入详情）
jiufire customer get <客户ID>                   # 公海客户只返回公司名/国家/行业/官网；私海含前5个联系人
jiufire customer overview <客户ID>        # 准备跟进前首选：详情+联系人+最近联系记录+报价+销售，一次调用（公海客户不支持）
jiufire customer contacts <客户ID>        # 公海客户不支持：需走私海入口或先在 ERP 认领
jiufire customer followups <客户ID> [--type contact|mail|suggestion|clue|all]  # 公海客户不支持
jiufire customer followup options [--mode <跟进方式>]
jiufire customer create --name .. --country .. --contact-name .. --set contactPhone=.. [--set key=值 ...]  # 需确认
jiufire customer contact add --customer <ID> --name .. [--phone ..] [--email ..] [--set key=值 ...]       # 需确认
jiufire customer followup add --customer <ID> [--content ..] [--set contact=.. --set followUpMode=.. --set contactType=..]  # 需确认

jiufire product list [--keyword ..]
jiufire product get <产品ID>
jiufire product suppliers <产品ID>        # 货源：哪些供货商供这个产品
jiufire product create --name .. --set pdEnName=.. --set categories=.. --unit 个 [--spec ..] [--model ..] [--set key=值 ...]  # 需确认

jiufire supplier list [--keyword ..]
jiufire supplier get <供货商ID>
jiufire supplier create --name .. --country .. --set province=.. --set establishDate=yyyy-MM-dd [--set key=值 ...]  # 需确认

jiufire mail accounts
jiufire mail list --account <ID> [--folder inbox|sent|draft] [--unread]
jiufire mail search [--from ..] [--keyword ..] [--since yyyy-MM-dd]
jiufire mail get <邮件ID> [--full]
jiufire mail draft create [--account <ID> | --from <地址>] --to .. [--cc ..] [--bcc ..] --subject .. --body-file reply.txt [--reply-to <邮件ID>]  # 只存草稿，需确认
```

每个命令都有 `--help`，带示例。所有写命令都支持 `--set key=值`（可重复），覆盖网页新建表单的全部字段；key 以 `jiufire meta fields <写操作>` 为准。

## 5. 常用流程（Playbook）

### 5.0 所有写操作的通用步骤（新建客户/联系人/联系记录/供货商/产品）

1. `jiufire meta fields <写操作>` 查看字段：`required=true` 的是必填（`requiredBy` 说明是“页面固定必填”还是“字段配置必录”），`defaultValue` 是不填时采用的默认值，`kind=OPTION` 的取值要匹配系统字典/档案。
2. 从邮件/对话中能确定的字段直接填；**必填但确定不了的，先问用户**。有默认值的必填项可以用默认值，但要在预览里让用户看到并可修改。
3. 选项字段不确定写法时，`jiufire meta options <写操作> <key> -k <关键字>` 查可选值（省州、城市要带 `--parent country=..`、`--parent province=..`），用返回的名称或编码。
4. 执行写命令：常用字段有专门参数，其他一律 `--set key=值`。
5. **退出码 2 且错误码 87026**：`error.issues` 逐项列出问题——`MISSING` 是缺少必填，向用户要值；`INVALID` 是在字典/档案里找不到唯一匹配，从 `candidates` 里选或用 `meta options` 查；`HIDDEN` 是本组织已隐藏该字段，去掉它；`UNKNOWN` 是不支持的 key。补齐后重跑同一条命令（会重新得到预览）。**不要编造取值，也不要为了通过校验把不确定的内容塞进备注之类的文本字段。**
6. 预览（退出码 6）→ 完整展示 willWrite、defaults、warnings → 用户确认 → 原样加 `--confirm`。用户要改默认值就用 `--set` 改后重新预览。

### 5.1 “查一下 ACME 这个客户” / “ACME 最近怎么样，帮我准备跟进”

1. `jiufire customer search "ACME"`，返回 `team`（私海，含编号/成交状态/分管人）与 `pool`（公海，只有公司名/国家/行业/官网）两个结果集；多条命中时按来源分组列出，请用户选择。公海客户看联系方式或跟进需走私海入口或先在 ERP 认领。
2. 选定后 `jiufire customer overview <ID>`（只调一次），据此写简报：基本信息、主要联系人、最近联系记录、最近报价与销售、建议的跟进要点。
3. 需要更多跟进时再 `jiufire customer followups <ID> --page 2`。

### 5.2 “把这封询盘建成客户”

1. `jiufire meta fields customer.create` 看本组织的必填项。从邮件/对话中提取：公司名、国家、官网、联系人姓名、邮箱、电话、需求产品。必填项确定不了时先问用户。客户联系人至少要一种联系方式（电话、WhatsApp、微信等，邮箱不算）。
2. 查重：`jiufire customer search "<公司名>"`；可能重复时先问用户是否仍要新建。
3. 成交状态、跟进状态、客户等级等有默认值；用户另有要求时用 `--set`，取值用 `jiufire meta options customer.create <key>` 查。
4. `jiufire customer create ...` → 得到预览（退出码 6）→ **完整展示 willWrite、defaults 与 warnings → 等用户确认** → 原样重跑加 `--confirm <token>`；退出码 2 + 87026 按 5.0 第 5 步处理。
5. 返回的 `customerId` 告诉用户。若还要补联系人或记录跟进，分别走 5.3 / 5.4，各自确认。

### 5.3 新增联系人

`jiufire customer contact add --customer <ID> --name .. --phone ..` → 预览 → 用户确认 → `--confirm`。至少一种联系方式（邮箱不算）；预览提示“已有同名或同邮箱联系人”时，提醒用户可能重复。

### 5.4 记录一次跟进

1. `jiufire meta fields customer.followup.create --customer <ID>`；联系人、跟进方式、联系方式都必填，可用 `jiufire meta options customer.followup.create contact --customer <ID>` 等查可选值。
2. `jiufire customer followup add --customer <ID> --content .. --set contact=<姓名> --set followUpMode=<方式> --set contactType=<联系方式>`；联系号码不填时取联系人在该联系方式下的号码，主题不填时与网页一样取跟进内容第一行的前 20 字（要更贴切的主题就用 --theme 指定）。
3. 预览 → 确认 → `--confirm`。

### 5.5 产品与供货商

- “看下某产品”：`product list --keyword` 定位 → `product get <ID>`；问“谁供货/厂家货号”用 `product suppliers <ID>`。
- 注意：这里的“货源”是产品与供货商的对应关系，不是规格 SKU。
- 新建产品：与网页产品档案一致，中文名称、英文名称、产品分类、计量单位必填（另加本组织字段配置的必录项）；分类默认「未分组」；海关编码选定后海关中英文名、税率、计量单位自动带出。包装信息、货源各可带一行（key 以 `pack`、`supplier` 开头），指导价请到 ERP 补。中文名、型号、中英文规格都相同视为重复，会直接失败并给出已存在的产品。
- 新建供货商：名称、分管人、分类、等级、国家、省州、成立日期必填（另加字段配置必录项）；联系人可不填，填写时姓名和联系电话必填；填注册资本必须同时填币别；付款条件选“指定日期”要填付款日期、选“账期”要填天数、选“自定义”要填自定义条件。同名或同统一社会信用代码会失败；预览里的“疑似重复”要提醒用户。

### 5.6 邮件

- “今天有没有 ACME 的邮件”：先 `customer contacts` 拿到对方邮箱，再 `mail search --from <邮箱> --since <今天>`。
- 看详情 `mail get <ID>`（默认正文前 4000 字，需要全文再加 `--full`）。
- “帮我起草回复”：先写好正文给用户看，用户认可后保存到文件，`mail draft create ... --body-file reply.txt --reply-to <邮件ID>` → 预览 → 确认 → `--confirm`。**CLI 只能存草稿，发送请用户到 ERP 邮箱里操作。**
- 发件邮箱用 `--account <ID>` 或 `--from <地址>`，必须是用户自己的邮箱账号；都不填时与网页一样取第一个邮箱账号（预览里会标“默认”，要提醒用户）。收件人、主题、正文可以后补，但不能全空。

### 5.7 场景技能

下列场景有专门的技能，按场景改用对应技能（本技能的安全规则仍然适用）；没有安装时运行 `jiufire skill show --name <技能名>` 阅读。

| 用户想做的事 | 技能 |
|---|---|
| 客户背调：核实客户真假、规模、风险，找对方老板和采购 | `jiufire-customer-research` |
| 处理询盘：判断真假与骗子邮件、查重、建档、起草回复 | `jiufire-inquiry-triage` |
| 供货商背调：核实工厂或贸易商、经营风险、资质 | `jiufire-supplier-research` |
| RFQ 报价准备：拆询价明细、匹配产品与货源、给供货商询价 | `jiufire-rfq-prep` |
| 产品上下游供应链：产业带、替代供应商、进口国与买家 | `jiufire-supply-chain` |

## 6. 不要做的事

- 不要编造客户、产品、金额或 ID；查不到就如实说。
- 不要在一次回答里连续执行多个写操作的 `--confirm`。
- 不要为了“完成任务”去拼接或猜测 ERP 的其他 HTTP 接口。
- 不要把令牌写进 jiufire 配置以外的任何文件，也不要在对话里完整复述令牌。

更多说明见 `references/`：术语（glossary.md）、安全与确认（safety.md）、排错（troubleshooting.md）。
