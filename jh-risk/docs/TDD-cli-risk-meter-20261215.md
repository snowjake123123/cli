# TDD：GGXM-7458 CLI 风控计量接入（jh-risk）

- 需求：GGXM-7458 久火 CLI 敏感数据脱敏与风控接入（评审稿第 3 节「CLI 风控接入」）
- 分支：`mcf/feature/7458/cli_desens_risk`（基于 `origin/master` 9400e4c，release 20261130）
- Worktree：`D:\code\jh-risk-worktrees\mcf-feature-7458-cli-desens-risk`
- 日期：2026-12-15
- 本期范围：jh-risk 服务端 CLI 计量/处置能力；flyway 脚本结论见第 8 节；huake-erp Agent 渠道接入、jh-cli 提示为后续联调任务（另开仓库分支）。

## 1. 目标与口径

| 指标 | 聚合维度 | 去重/计量口径 | 处置（评审建议值） |
| --- | --- | --- | --- |
| 请求频率 | 租户 + 组织 + 员工，聚合该员工全部 CLI 令牌 | 固定窗口加权计数；列表、搜索、详情、重复查询、批量查询均计入，批量按 `weight`（1–100）加权 | 超限写 CLI 专用冷却标记，默认冷却 **300 秒**；**不写用户全站锁、不影响网页** |
| 详情日次数 | 员工 + 组织 + 受控模块 + 业务日 | 按业务档案归一键 `archiveKey` 去重；同一客户的详情/全景/联系人/跟进归并为同一键；邮件详情用 `mail:{mailId}` | 复用模块日限额、覆盖限额、白名单、梯次、事件、锁定与临时解锁窗口 |
| 列表日返回量 | 同上 | 按本次返回的不同档案 ID 跨查询条件、页码、CLI 令牌去重；空列表不增，重复 ID 不增 | 默认 `0`（**暂不启用**，阈值待试点数据确定）；启用后超限暂停返回「新增」档案，已返回过的档案仍可按详情额度访问 |
| 邮件 | 频率 + 详情 | 邮件列表/搜索计入频率；邮件详情按邮件 ID 以 `mail:{id}` 走详情计数（需邮件模块已配置为受控模块） | 同上 |
| 多组织 | 所有 Key 自带租户/组织前缀 | 切换组织分别计量；切换账号归属原始操作人（沿用 `SecurityUtil.getOriginSimpleUser`） | — |

> 业务日沿用现有服务器自然日 `yyyyMMdd`（与网页浏览计数一致）。如后续确认 ERP 存在独立业务日历，再统一替换日期来源。

## 2. 与现有网页风控的关系

不改动网页网关主链路 `RiskCheckService#doCheck`，新增 CLI 专用编排，底层能力全部复用：

- 计数 Key：`risk:browse:{user}:{module}:{date}`（CLI 新档案与网页共享当日总额）。
- 资源去重 Hash：`risk:resource:{user}:{module}:{date}`；网页 field 为请求路径，CLI field 为 `archive:{archiveKey}`。
- 模块锁 `risk:status`、用户全站锁 `risk:user:block`、临时解锁窗口 `risk:unlock:window`、白名单（用户/角色）、覆盖限额、全局梯次、事件与通知均沿用。
- 解锁隔离已由 `RiskEventService#refreshUserBlockCache` 保证：解除单个模块事件后按 DB 剩余有效锁定重建用户级 Key，不会误清其他模块锁定。

**过渡限制（需 huake-erp 网页侧后续接入归一键才能完全闭合）**：网页当前以 HTTP 路径作为去重 field。同一档案若先经网页访问（path field）再经 CLI 访问（`archive:` field），在网页侧尚未上报归一键前，去重集合中是两个 field，极端情况下同一档案可能各计一次。CLI 与 CLI 之间、以及 CLI 与未来已改造的网页归一键之间完全共享。该限制与接入方案在第 7 节列为后续任务。

## 3. 接口契约

### `POST /risk/cli/meter`

服务间接口，无 `/system` 前缀（不走管理端鉴权拦截器）；通过 `X-Token`/`Authorization` 解析用户，请求体不接受租户/用户自报。主服务应经内网/服务发现（`lb://jh-risk-biz`）调用，不直接暴露给公网 CLI。

请求体 `RiskCliMeterReqVo`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| metricType | string | 是 | `FREQUENCY` / `DETAIL` / `LIST` |
| moduleId | long | 否 | 受控模块 ID，优先；与 requestUri 二选一 |
| requestUri | string | 否 | 逻辑资源路径，moduleId 为空时复用网页路径匹配 |
| archiveKey | string | DETAIL 必填 | 档案归一键，如 `customer:10001`、`mail:20002`；**只传 ID，不传名称/电话等敏感值** |
| archiveIds | string[] | LIST 使用 | 本次返回的档案 ID 集合 |
| weight | int | 否 | 批量权重，默认 1，服务端截断到 1–100 |

响应 `RiskCliMeterRespVo`（HTTP 恒为 200）：

| 字段 | 说明 |
| --- | --- |
| allowed | 是否允许继续/返回数据 |
| reason | `PASS` / `COOLDOWN` / `BLOCKED` / `LIST_LIMIT` / `PARAM_INVALID` / `RISK_UNAVAILABLE` |
| message | 可直接展示给 CLI 用户的中文提示（不含原始敏感数据） |
| monitored | 模块是否受控；false 表示未配置/限额 0，直接放行 |
| count/limit/remain | 当前计量值、限额、剩余额度（按指标语义分别为频率加权数/详情档案数/列表档案数） |
| retryAfterSeconds | 冷却剩余秒数（COOLDOWN） |
| lockUntil / unlockUntil | 锁定截止 / 临时放行截止 |
| whitelisted / unlocked | 白名单或解锁窗口豁免标记 |
| eventId | 日限额锁定关联事件 |
| serverTime | risk 服务端时间，避免依赖 CLI 本地时钟 |

调用编排建议（huake-erp Agent 渠道）：

1. 每次 CLI 业务命令先调 `FREQUENCY`（帮助、登录态/状态查询类命令由主服务豁免，不调用）。
2. 详情类查询前调 `DETAIL`（archiveKey 由业务服务按主档案归并生成）；`allowed=false` 时不执行查询并输出 message / 冷却时间，CLI 不得自动重试。
3. 列表/搜索查询完成、序列化返回前调 `LIST` 并传入本页档案 ID；`LIST_LIMIT` 时不输出本批新增名录，返回限额提示（已重复的历史 ID 不影响）。
4. 对超时、连接失败、非 200 或无法解析的响应，主服务按 `RISK_UNAVAILABLE` 处理：拒绝敏感查询并提示稍后重试（帮助/状态查询除外）。

## 4. Redis Key 与配置

新增 Key（前缀仍自动拼接 `{tenant}:{org}:`）：

| 枚举 | 模板 | TTL |
| --- | --- | --- |
| RISK_CLI_RATE_WINDOW | `risk:cli:rate:{userId}:{windowIndex}` | 窗口 +5s |
| RISK_CLI_COOLDOWN | `risk:cli:cooldown:{userId}` | 冷却秒数（默认 300） |
| RISK_CLI_LIST_RESOURCE | `risk:cli:list:resource:{userId}:{moduleId}:{date}` | 26h，Hash field=档案ID |

配置（`application.properties`，支持环境变量覆盖）：

```properties
risk.cli.rate.window-seconds=60        # 频率窗口，评审未给数值，工程默认待校准
risk.cli.rate.max-requests=300         # 窗口加权请求上限，工程默认待校准
risk.cli.rate.cooldown-seconds=300     # 冷却时长，评审建议 5 分钟
risk.cli.list.default-daily-limit=0    # 列表日档案上限，0=不启用，阈值待试点
```

> 频率阈值与列表阈值评审稿未给出确定数字（列表明确要求上线前依据试点数据确定）。当前以配置默认值落地，不写死业务阈值；业务确认后改配置或按模块细化，无需改代码。

## 5. 故障与安全策略

- 身份缺失（租户/组织/员工任一为空）：`RISK_UNAVAILABLE`，不放行。
- 计量过程未捕获异常：`RISK_UNAVAILABLE`，由主服务对敏感查询 fail-closed；网页 `/risk/check` 仍保持既有 fail-open，互不影响。
- 模块未配置、停用或限额为 0：`monitored=false` 放行（与网页 PRD「0=不监控」一致），不属于故障。
- 日志只记录 userId、metric、moduleId、数量与异常，不打印 archiveIds 全量及任何客户敏感字段。
- 不新增审计列、不做按人批量令牌销毁（遵循评审稿第 4 节）。

## 6. 测试用例（建议联调/自测）

| 编号 | 场景 | 预期 |
| --- | --- | --- |
| CLI-F-01 | 同一员工两枚 CLI 令牌在窗口内累计超过频率阈值 | 第二枚起返回 COOLDOWN 与 retryAfterSeconds；冷却 Key 为员工级；网页浏览不出现用户锁 |
| CLI-F-02 | 冷却期内重复请求 | 持续 COOLDOWN，剩余时间递减；到期自动恢复 |
| CLI-D-01 | 同一客户的详情、全景、联系人、跟进使用相同 `customer:{id}` | 当日详情 count 只增加 1 |
| CLI-D-02 | 网页已产生浏览计数后 CLI 访问新档案 | 共享 `risk:browse:count` 与模块限额（归一键完全闭合待网页改造，见第 2 节） |
| CLI-D-03 | 命中白名单/临时解锁窗口 | allowed=true，whitelisted/unlocked=true，不计数 |
| CLI-D-04 | 日限额命中 BLOCK 梯次 | blocked=true、lockUntil、eventId；写模块锁与用户全站锁；CLI 与后续网页请求均被拒 |
| CLI-L-01 | 列表跨页/跨筛选/重复令牌返回重叠 ID | 仅新增 ID 计入；空页不增 |
| CLI-L-02 | 启用列表上限后某页新增 ID 将越限 | 返回 LIST_LIMIT，本批新增 ID 回滚，计数不越限；已存在 ID 仍可访问 |
| CLI-M-01 | 切换组织 | Key 前缀不同，额度独立 |
| CLI-M-02 | 邮件列表高频请求 / 邮件详情重复打开 | 列表计入频率；同一 `mail:{id}` 详情只计一次 |
| CLI-E-01 | 无 Token / risk 内部异常 / 超时 | 主服务按 RISK_UNAVAILABLE 拒绝敏感查询；帮助与状态查询豁免 |
| CLI-U-01 | 管理员解除 A 模块事件，B 模块仍锁定 | 用户全站锁按 B 到期时间重建，B 不被提前解锁（既有逻辑回归验证） |

## 7. 后续联调任务（不在本仓库本批提交）

1. **huake-erp**：在 Agent/CLI 渠道（`common-config/.../agent/`）增加 risk 调用客户端与编排：命令前 FREQUENCY、详情/列表返回前 DETAIL/LIST、fail-closed 与冷却提示；按业务对象生成归一键（客户/供货商/产品/邮件等）；网页详情链路后续也上报同一归一键以闭合跨端去重。
2. **jh-cli**：接收并展示服务端冷却/锁定文案与等待时间，停止自动重试；不本地伪造风控阈值。
3. **jh-gateway**：确认 `/api/risk/cli/**` 不经网页 `RiskControlGlobalFilter` 重复计数（现有排除 `/api/risk/**`）；服务间直连可不经过网关。
4. 阈值试点后：频率窗口/上限、列表日上限、邮件受控模块种子（risk_module 为菜单驱动，需在各组织配置或提供初始化脚本）。

## 8. flyway 与数据库变更结论

- 已核实 `risk_*` 表由 jh-risk 自有 `resources/sql/risk_control.sql` 及运维手工脚本维护，flyway 主库 `migration/` 中无 risk 建表脚本；`RiskCommonMapper` 通过 `${erp_db}` 跨库只读 ERP 用户/角色表。
- 本期频率、冷却、列表去重均使用 Redis，详情计数/事件/锁定复用现有表，**不产生 ERP 主库 DDL/DML**，因此 flyway worktree `mcf/feature/7458/cli_desens_risk` 本批无脚本提交（分支已按要求创建，供后续 ERP 菜单/权限或归一键相关脚本使用）。
- 若后续决定列表返回量落库审计（本期评审稿明确不新增审计列），再在 jh-risk 增量 SQL 与 flyway（若确认 risk 与主库同实例且纳入 flyway 管理）补充 `list_count` 等变更。

## 9. 已变更文件（jh-risk-biz）

- 新增 `model/enums/RiskCliMetricEnum.java`、`RiskCliReasonEnum.java`
- 新增 `model/vo/req/RiskCliMeterReqVo.java`、`model/vo/resp/RiskCliMeterRespVo.java`
- 新增 `service/RiskCliMeterService.java`、`controller/RiskCliController.java`
- 修改 `model/enums/RiskRedisKeyEnum.java`（3 个 CLI Key）
- 修改 `service/RiskCheckService.java`（新增 `resolveCliModule`、`getCliUserBlockUntil`、`checkCliModuleAccess`、`countCliArchive`，不改网页主链路）
- 修改 `src/main/resources/application.properties`（CLI 默认配置）

## 10. 编译与本地启动实测记录（2026-12-15）

**编译（JDK 17，`C:\Program Files\Java\jdk-17`）**

- `mvn -pl jh-risk-biz -am compile`：BUILD SUCCESS。
- `mvn -pl jh-risk-biz package -Dmaven.test.skip=true`：BUILD SUCCESS，产出 `jh-risk-biz/target/jh-risk-biz.jar`（约 197 MB，可执行 fat jar）。

**本地启动方式（不接入共享 dev 注册）**

当前网络可达 Nacos `10.0.0.121:8848` 与 Redis `10.0.0.22:6379`，但 dev 数据源域名 `jiuhuo.mysql.polardb.rds.aliyuncs.com:3306` DNS 无法解析；且 `TenantRemoveWorker` 在 Bean 构造期同步取连接，默认会使上下文启动失败。仅为验证不依赖数据库的频率/鉴权链路，使用以下临时参数启动（**数据库恢复后无需** `tenant.remove.enabled=false`）：

```powershell
java -jar jh-risk-biz.jar `
  --spring.profiles.active=dev `
  --spring.cloud.nacos.discovery.enabled=false `
  --tenant.remove.enabled=false `
  --risk.inner.secret=local-verify-secret-7458 `
  --risk.cli.rate.max-requests=3 `
  --risk.cli.rate.window-seconds=60 `
  --risk.cli.rate.cooldown-seconds=60
```

服务在 `127.0.0.1:8077` 启动，`POST /risk/cli/meter` 实测（测试身份 `tenant=org=99907458,user=99907458001`，HTTP 均为 200）：

| 用例 | 入参/头 | 实际返回 |
| --- | --- | --- |
| 无身份 | 无 Token、无内部密钥/身份头 | `allowed=false, reason=RISK_UNAVAILABLE` |
| 密钥错误 | `X-Risk-Inner-Secret=wrong` + 身份头 | `RISK_UNAVAILABLE`（不暴露鉴权细节） |
| 密钥正确但缺 userId | 密钥通过、无 `X-Risk-User-Id` | `RISK_UNAVAILABLE` |
| 频率窗口 1~3 次 | `FREQUENCY,weight=1` | 依次 `count=1/2/3`，`PASS`，`remain=2/1/0` |
| 第 4 次越限 | 同上 | `COOLDOWN`，`count=4,limit=3,remain=0,retryAfterSeconds=60` |
| 冷却期内再请求 | 同上 | `COOLDOWN`，`retryAfterSeconds` 递减（实测 59） |
| 非法 metric | `metricType=UNKNOWN` | `PARAM_INVALID` |
| DETAIL（DB 不可用） | `DETAIL` + `requestUri` + `archiveKey` | 异常被编排兜底为 `RISK_UNAVAILABLE`（非 HTTP 500），符合 fail-closed |
| LIST（DB 不可用） | `LIST` + `archiveIds` | 同上 `RISK_UNAVAILABLE` |

测试写入的 Key 均带 `99907458:99907458:` 租户/组织前缀，频率/冷却 Key TTL 分别约 120s/60s，自动过期，未做手工清理。

### 10.1 可达测试库 `test-risk` 复测（2026-12-15）

测试环境 MySQL 代理 `10.0.0.10:6033` 上，jh-risk 独立库为 **`test-risk`**（ERP 主库为同实例 `test-erp`，无 `risk_*` 表；另有 `test-mail`/`test-wms` 等）。`test-risk` 表与种子齐全（`risk_module` 889 行、`risk_global_tier(_item)`、`risk_event`、`risk_whitelist(_role)` 等）。启动时通过命令行覆盖数据源与跨库变量（**账号密码经环境变量/临时参数传入，不写入仓库配置**），并继续关闭 Nacos 注册与租户删除 Worker：

```text
--spring.datasource.url=jdbc:mysql://10.0.0.10:6033/test-risk?...
--spring.datasource.username=<DB_USER>      # 临时传入，不提交
--spring.datasource.password=<DB_PASS>      # 临时传入，不提交
--mybatis-plus.configuration.variables.erp_db=`test-erp`
--spring.cloud.nacos.discovery.enabled=false
--tenant.remove.enabled=false
--risk.inner.secret=<临时密钥>
--risk.cli.list.default-daily-limit=2       # 仅为验证列表回滚，临时调小
```

使用真实租户 `1759768598450192384`、组织 `1759768598739599360`、客户管理模块 `moduleId=1100000000000000002`（默认限额 200），HTTP 均为 200：

| 用例 | 结果 |
| --- | --- |
| DETAIL 新档案 K1 | `PASS count=1 remain=199`，模块名「客户管理」，`whitelisted=false` |
| DETAIL 重复 K1 | `PASS count=1`（同一 `archive:` field 去重，不重复计数） |
| DETAIL 新档案 K2 | `PASS count=2 remain=198` |
| LIST 首批 `[a,b]`（日额临时=2） | `PASS count=2 remain=0` |
| LIST 重叠批 `[b,c]` 越限 | `LIST_LIMIT count=2`，新增 `c` 整批回滚 |
| LIST 仅含已存在 `[a]` | `PASS count=2`（历史档案不新增计数、仍可返回） |
| LIST 再请求新 id `[d]` | 仍 `LIST_LIMIT count=2`，反证 `c` 已回滚、集合未越限 |
| 跨组织（org 与模块归属不一致） | `PASS monitored=false`，不计量（多组织隔离） |

**仍待覆盖**：白名单/临时解锁窗口命中、日限额 BLOCK 梯次与 `risk_event` 落库、用户全站锁重建（需构造梯次阈值或经管理端/Redis 造数，避免直接改共享库）；huake-erp Agent 拦截器/切面与 jh-cli 退出码的端到端联调（需可用 Agent API Key 与测试客户数据）；jh-cli 需在安装 Go 的环境执行 `go build ./...`。

> 代码已 `git add`，未 commit；提交前按项目规范在 JDK17 下执行 `mvn validate`。

### 10.2 2111 试点组织「LIST 限额 + DETAIL 锁定 + 全站锁」完整造数实测（2026-12-15）

为覆盖 10.1 遗留的 BLOCK 梯次、`risk_event` 落库与用户全站锁，在共享 `test-risk` 以**固定测试 ID** 临时造数，测完已物理删除并核对残留为 0：

- 租户/组织：`2111983603636174848` / `2111983604097548288`；计量身份使用无角色测试用户 `1900000000000007499`，避开总经理默认豁免（不改动真实账号角色）。
- `risk_module=1900000000000007471`（`menu_id=5`、`default_limit=1`、`detail_paths=/crm/customer/`、enabled）。
- `risk_global_tier=1900000000000007472`（`unlock_policy=DAWN`、`force_unlock_hours=1`）+ `risk_global_tier_item=1900000000000007473`（`PERCENT/100`、`BLOCK_ONLY`、`lock_policy=FORCE`、`lock_hours=1`）。
- 启动参数 `--risk.cli.list.default-daily-limit=2`，并把频率阈值调大避免干扰。

判定顺序（`RiskCliMeterService.meter` / `RiskCheckService`）：入口先查**用户全站锁** `getCliUserBlockUntil`，再处理 FREQUENCY 与模块解析；DETAIL/LIST 经 `checkCliModuleAccess`（用户白名单 → 角色白名单 → 总经理默认豁免 → 模块锁 → 临时解锁窗）。注意总经理身份会被 `RiskWhitelistService.isGmDefaultExempt` 短路，并在首次请求时幂等写入一条**角色维度**白名单 `risk_whitelist_role`（`module_id=0`、`create_by=-1`）；本轮自动生成行 `whitelist_id=2132737789332365313` 测完已一并删除。

直连 `POST /risk/cli/meter`（HTTP 恒 200，内部头 `X-Risk-Inner-Secret` + `X-Risk-User/Tenant/Org-Id`）实测：

| 步骤 | 请求 | 响应 |
| --- | --- | --- |
| LIST 首批 | `[L1,L2]` | `PASS count=2 limit=2 remain=0` |
| LIST 越限批 | `[L2,L3]` | `allowed=false reason=LIST_LIMIT count=2`，新增 `L3` 整批回滚（已存在的 `L2` 保留） |
| LIST 重复批 | `[L1]` | `PASS count=2`，已存在 ID 不重复计数 |
| DETAIL 首个新档案 | `customer:e2eD1` | `PASS count=1 limit=1`（阈值 `ceil(1*100/100)=1`，严格 `count>threshold` 才命中，故不锁） |
| DETAIL 第二个新档案 | `customer:e2eD2` | `reason=BLOCKED count=2`，`lockUntil` 为 +1 小时，返回 `eventId=2132738397967818754` |
| 锁定后任意计量 | `FREQUENCY` | 入口全站锁前置返回 `BLOCKED`，`lockUntil` 与模块锁一致，证明用户锁优先于频率与模块白名单 |

`risk_event` 落库核对：`status=BLOCKED`、`handle_type=BLOCK_ONLY`、`notify_status=NONE`（BLOCK_ONLY 不发通知）、`hit_count=2`、`actual_threshold=1`、`effective_limit=1`、`lock_until` 正确，`delete_flag=0`；`risk_unlock_log` 无关联引用。

清理（已执行并校验全为 0）：按固定 ID 删除 `risk_event`/`risk_global_tier_item`/`risk_global_tier`/`risk_module` 与本轮自动角色白名单；Redis db15 按测试 ID 删除 `risk:status`、`risk:browse`、`risk:resource`、`risk:cli:list:resource`、`risk:tier:hit`、`risk:user:block` 及组织级 `risk:module:config` 缓存；未对共享库做其他改动。
