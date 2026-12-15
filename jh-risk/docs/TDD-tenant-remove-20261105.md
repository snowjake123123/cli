# TDD：risk 租户清理执行器

## 2026-11-27 数据库死锁在事务外有限重试

同步共享 common-tenant-remove 的并发 prepare 修复：第一次查询不锁不存在的任务行，以现有唯一键原子建本地任务，重复请求不覆盖已有计划、范围和断点。同租户不同任务的冲突继续拒绝接管；无需 DDL。

本服务 TenantRemoveWorkerController 的数据库动作入口调用 TenantRemoveSqlRetry，再调用独立 Worker 的声明式事务方法。仅对 JDBC/Spring 异常链中的 MySQL 1213，在上一次事务回滚后最多尝试三个独立事务，并在事务外短暂抖动退避；1205、网络、唯一键、权限及安全诊断不重试。外部资源 cleanup 不接入该重试。

三次失败通过原有内部诊断响应返回中文原因并保留底层 cause，线程中断保留中断标志。任务及租户范围不变，不恢复登录、不移动断点。本轮未改业务代码、配置或依赖版本，需同步发布新共享核心及本服务制品、重启相关全部实例。

共享验证包括生产源码离线执行的 8 个 prepare 并发/范围场景、14 个重试分类/上限/中断场景，以及本 Controller 的 Java 17 AST、鉴权先于回调、事务代理入口及编码/差异格式检查。测试库仅只读核对既有死锁报告和索引/任务状态，未执行编译、数据库写入、真实并发、服务重启或实际清理。详细根因见 huake-erp/doc/租户清理/TDD-tenant-remove-20261105.md 的同日死锁章节。

## 2026-11-17 四服务编译兼容与 IDEA 模块清理

按用户要求，RiskNotifyFeignClient 的 Authorization 入参及 RiskNotifyService 两处调用全部保留，不修改这两个已恢复的业务文件。公共 SecurityCons 恢复 AUTHORIZATION_VALUE 兼容常量，值为空字符串并标记 Deprecated；它只表示无在线凭证，不是有效访问令牌。后台通知继续携带 Feign-Request 和目标租户的 SecurityCurrentUser，由主服务现有认证逻辑恢复业务身份；有真实会话的调用应传入实际访问凭证。更新 base-model 后再构建 Risk，不恢复历史硬编码占位令牌。

保留入参后的本轮复核：base-model 本地 install 和 Risk 的 Maven compile 均通过，92 个业务源文件完成重新编译；两个 Risk 业务文件与用户恢复版本一致。兼容常量会产生 Deprecated 警告，不影响构建。未联调真实通知接口，团队和 CI 构建前需发布或安装包含该常量的 base-model。

本机先安装修复后的 ERP 父 POM、base-model 和 common-tenant-remove（2.22.0-SNAPSHOT），再编译各独立服务。团队及 CI 环境须先发布更新后的 jh-dependencies、相关 ERP 父 POM、base-model 和 common-tenant-remove，再构建消费服务；不能仅发布改名后的清理组件而遗漏邮件所需的公共模型。

IDEA 只导入 huake-erp 根 POM，由父模块自动加载 common-tenant-remove，不再额外导入该子模块。工作区已移除重复的独立导入及 jh-common-tenant-remove、tenant-remove-core 的失效编译/编码条目；IDEA 运行期间可能回写旧模型，需完成 Maven 全量重载后确认旧节点消失。无需删除源码或整个 .idea 目录。

验证：JDK 17 下 Chat、Mail、WMS、Risk 的 Maven compile 均通过，保留现有 Checkstyle/Enforcer。公共模块本地 install 跳过测试；未启动服务、联调通知/清理接口、部署或发布远程 Maven 仓库。IDEA 自动操作被“检测到用户输入”中断，本次未确认工具窗口重载结果。

## 2026-11-17 清理核心命名与统一依赖

公共核心目录和 artifactId 统一为 common-tenant-remove，Java 包名沿用 com.huake.erp.tenantremove.core。模块版本继承 huake-erp-common，由 ERP 的 revision 确定。
jh-dependencies 的 dependencyManagement 使用 ${jh.main.version} 管理该组件，当前为 2.22.0-SNAPSHOT。ERP、Mail、Chat、Risk 使用 2.22.0-SNAPSHOT 父 POM，业务依赖省略 version。
WMS 使用 Boot 4 父 POM，在自己的 dependencyManagement 中复用 jh.main.version 管理清理核心，公共组件基线同步为 2.22.0-SNAPSHOT。新坐标发布版本须与生产模块的继承版本一致。

先发布或安装更新后的 jh-dependencies，再以新坐标发布或安装 common-tenant-remove，最后更新消费服务的 Maven 模型并执行 validate。校验中的版本缺失通常表示使用方尚未取得新的父 POM，不能通过在各业务模块填入应用自身 revision 解决。

## 2026-11-12 移除逐行快照表

当前无快照协议使用 stream-v1 表计划和 STREAM 全局执行模式。本节覆盖前文逐行快照、done 标记和快照回收说明。运行时代码不查询、写入或删除 sys_tenant_remove_row，仅将既存同名表作为历史控制表排除；新建库脚本不再创建该表。

任务按准备计划、撤销登录与旧事务排空、分页资源回收、五库分批删除、五库残留复核、最终复核推进。内部使用 ready 动作确认表计划，旧 snapshot 动作被拒绝，防止旧协调器越过资源回收阶段。每个删除批次最多选择 500 个真实主键，随后按主键删除，与表断点共用声明式事务。重试扫描该表剩余归属记录，不保存全量主键，也不使用 OFFSET。

先子后父顺序同时包含真实外键和归属子查询依赖，维护自定义归属 SQL 时使用明确的 FROM/JOIN 引用，以便提取依赖。biz_follower_change_pairs、wms_packing_direct_mirror_backup 改为依赖仍存在的父记录，并在父表之前清理。循环依赖、未知归属、规则变化和保留表冲突仍阻断。删除父表前重查相关子表，出现晚到明细则报错。

资源每页最多 25 条，直接读取尚未删除的业务表。每次调度最多推进 20 页，页间检查两秒时间预算、锁归属和 revision，每页单独提交游标。邮箱/沟通账号优先关闭，再分页删除其独立资源；共享文件仅删除关联。ERP 在全部实例及邮件对象删除调用成功后才通过 revision 条件更新全局 resource_cursor。失败、超时或进程重启会重放当前页，删除接口须保持幂等。资源全部完成后才进入业务删除，库表删除后再次清理 ERP 缓存与在线索引。

已有 ERP 库先停止旧协调器并执行 huake-erp/sql/temp-tenant-remove-stream-20261112.sql，新增 execution_mode 和 resource_cursor；首次建库使用更新后的 temp-tenant-remove-20261105.sql。统一发布 common-tenant-remove 和五个 Worker，最后启动新版 ERP。
旧任务默认 SNAPSHOT，不自动修改其阶段或删除旧清单，未完成旧任务会明确失败。上线前用旧版本完成这些任务，再停止旧版、发布新版；已完成任务仍可查询。已有快照表和数据的物理移除由数据库发布流程在确认旧任务全部结束后处理，本轮不执行在线删表。
资源游标使用实际主键编码，最大 16384 字符；数据库只保存每任务的表计划、表级断点和一个资源页游标。

沿用仅禁用登录的范围。后台消息、同步任务或回调仍可能在资源回收后新增或改写对象，弱关联表在父记录删除后也可能产生无法归属的孤儿；此边界需要后台停写或各写入口的租户拦截才能完全消除。当前批次检查与最终归属查询不能作为并发后台写入完全停止的证明。
索引仍决定千万级删除成本，应在实际大表上检查归属列/关联列及主键的执行计划；本次未新增猜测性索引。

本轮通过 23 个 Java 文件的 JDK 17 语法检查、离线批次/事务回滚/组合主键分页/协议与 revision 断言，开发库规则依赖图无环，两条改动归属 SQL 的 MySQL EXPLAIN 通过。未编译、部署、执行迁移或真实删除，未进行千万级压测。

## 2026-11-10 风控库发布脚本和清理范围

| 数据库 | 已核对的结构 | 发布所需脚本 |
| --- | --- | --- |
| dev-risk | 已有两张清理控制表，缺 risk_whitelist_role | sql/temp-risk-role-ddl-20261110.sql |
| test-risk | 已有 risk_whitelist_role 和 Flyway 历史，缺两张清理控制表 | sql/temp-tenant-remove-20261105.sql |

清理脚本创建 sys_tenant_remove_step（本地断点）和 sys_tenant_remove_row（主键快照）。发布到实际 Risk 数据源，启用清理前用 SHOW CREATE TABLE 核对两张表的列、主键和索引。
已有表时，[MySQL 的 IF NOT EXISTS](https://dev.mysql.com/doc/refman/8.0/en/create-table.html) 不会补列或更新索引。已有旧结构的环境应基于差异单独升级，保留原任务断点。
角色白名单脚本独立发布，仅在缺表时补齐。test-risk 已应用 V1.0.1.0920.1035__risk_role_ddl.sql。
仓库的 resources/sql/risk_control.sql 含 DROP TABLE，仅作为初始化定义参考。

dev-risk 现有 10 张、test-risk 现有 11 张风控业务表均有 tenant_id 和真实主键，自动纳入清理。其中 risk_whitelist 与 risk_whitelist_role 都属于租户业务数据。
flyway_schema_history 由规则整表保留，清理控制表由共享引擎保护。以后新增业务表随业务迁移发布，保留真实主键和有效租户归属；无租户或组织列的表须补明确归属规则。

本轮只读核对两库表结构和租户列，未执行 DDL 或租户删除。

## 2026-11-10 复用风控 Redis 连接

Risk 的组件扫描范围未注册 RedissonClient。清理执行器改用 Spring Boot 自动装配的 StringRedisTemplate，沿用本服务 spring.redis.* 配置及 Lettuce 连接工厂。
清理接口通过凭证及任务快照校验后，在首批按目标租户的键前缀扫描，每批最多删除 500 个键。Redis 错误上报给 ERP，允许继续原任务。当前服务配置使用单节点 Redis。

部署后需验证启用清理时 Worker 正常创建、其他租户键保留、跨批删除以及 Redis 异常后可继续原任务。接口依据见 [Spring Boot Redis 自动装配](https://raw.githubusercontent.com/spring-projects/spring-boot/v2.7.8/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/data/redis/RedisAutoConfiguration.java) 和 [Spring Data Redis 游标扫描](https://docs.spring.io/spring-data/redis/docs/2.7.8/api/org/springframework/data/redis/core/RedisTemplate.html#scan-org.springframework.data.redis.core.ScanOptions-)。

## 2026-11-09 直接清理资源

新增 /worker/cleanup。按目标租户命名空间直接删除本服务 Redis 缓存。 下文外部回执为旧方案。

日期：2026-11-05；作者：sunxk；分支：sxk/feature/tenant_remove_20261105（来自 master）。

完整协议见 huake-erp/doc/租户清理/TDD-tenant-remove-20261105.md；持续维护见同目录 维护说明-tenant-remove.md。

本服务通过 common-tenant-remove:${jh.main.version} 共享元数据、真实主键快照、删除与复核实现，本地 Worker 使用声明式短事务，批次删除与 done/断点一起提交。
代码位于 jh-risk-biz/src/main/java/com/huake/erp/risk/tenantremove/，归属规则位于 jh-risk-biz/src/main/resources/tenant-remove-rules.properties。
先按既有脚本流程迁移 sql/temp-tenant-remove-20261105.sql，再与其他服务统一启用 tenant.remove.enabled 和 tenant.remove.secret。
脚本须纳入本服务既有数据库发布流程，本次未执行迁移。

准备阶段只生成计划。ERP 自动完成禁用登录及撤销会话后传入不可变组织范围及 loginBlockedAt，本服务固化屏障并等待此前数据库事务排空后才开始快照。
启用时必须显式具有全局 PROCESS 权限，否则不能证明其他事务已排空，启动即拒绝；当前仅角色间接赋权保守拒绝。
不包装业务 DataSource、不根据 SQL 数字推测租户；本次仅阻止用户登录，消息、任务、回调及外部直写未冻结，存在晚到数据风险。

所有服务完成快照后才能 DELETE；每批 500 个真实主键，不使用 OFFSET，不关闭外键，不排除逻辑删除记录。
新增 tenant_id 表自动加入，仅 org_id 表按 ERP 初始组织范围处理；无归属字段表必须补 relation/where/keep 规则。
普通新表必须有真实主键；缺规则、无效父表/列和不支持的无主键表在删除前失败。保留表须经确认后显式配置 keep；禁止用非唯一虚拟主键绕过。
变更表结构/归属时更新规则、资源定位字段、执行器及本 TDD；在途任务不接受新计划覆盖旧计划。

本地完成数据库删除只报告 DATABASE_DONE/VERIFIED，不表示全系统擦除成功。
资源清单按游标返回主键/路径及会话定位信息，仅内部专用凭证可访问；回收器还须核对实际部署资产和跨服务共享对象。
ERP 先收齐 FILES/CACHE/INDEX/SESSIONS/MQ/MANAGER 六类真实回执，允许再次复核并销毁临时清单；随后 WAITING_STORAGE 等待 DATABASE/BACKUP 在新屏障之后的实际回收证明，全部满足才 SUCCEEDED，不恢复旧租户任务。
当前自动撤销登录，不再等待停写回执；真实基础设施回收执行器尚待接入，不能用 MQ ACK、TTL 到期、逻辑标记或自动计时生成完成回执。

本次完成 Java 语法/公共类文件名/包路径、POM XML、表规则覆盖及适用间接归属 SQL LIMIT 0 检查；这些不证明实际数据归属或存储已回收。
未运行编译或单元测试，未执行真实删除和在线 DDL；发布前按主 TDD 在隔离环境演练共享数据、失败恢复、晚提交事务与物理回收。

## 2026-11-06 租户清理提示中文化

本服务的非法清理动作、数据库 PROCESS 权限要求和内部凭证拒绝提示改为中文；共享 common-tenant-remove 的归属规则、主键、停写和残留校验提示同步中文化。
状态/动作、请求路径、服务凭证、SQL 及批次删除行为保持不变，内部 Controller 拒绝分支补充中文原因。
需要更新共享核心工件和本服务后部署重启；旧失败任务中已存的英文 message 在继续原任务后重新生成，不通过直接修改任务表替换。
本轮 Java 语法/编码、提示覆盖及 SQL/协议不变断言通过；未执行编译、重启、任务重试或真实删除。

## 2026-11-06 共享归属引擎更新

风控规则仍由 tenant_id/org_id 自动覆盖，未发现需要新增的本地间接归属规则。共享核心新增 owner/direct-owner 严格归属检查及完全未开始快照任务的受限计划刷新，不改变本服务的自动覆盖、登录禁用或停写/回收凭证要求。
发版需与其他 Worker 一并加载更新的 common-tenant-remove；未编译、重启或调用真实清理任务。

## 2026-11-06 清理诊断显示实际库表

共享核心从当前执行连接 SELECT DATABASE() 读取真实数据库，归属缺失、主键/资源字段和残留等表级诊断显示 database.table，例如 dev-1-erp.outbox_message；库名仅用于提示，不改变删除 SQL 或租户范围。
可展示的库表诊断使用 TenantRemoveDiagnosticException。内部 Worker 在事务代理回滚后返回 success=false，并把具体原因保存在 data.message；ERP 失败分支优先读取该字段，避免统一异常或国际化将其改为“服务异常”。专用凭证校验仍在捕获分支之前，其他异常不通过此通道公开。
部署须同步加载新共享核心及五个 Worker 的内部 Controller，ERP 同时加载新的失败响应解析逻辑。历史持久化 message 不批量改写，重启旧包或刷新页面不会生成新诊断；未编译、重启或调用真实清理任务。

## 2026-11-06 整表保留白名单及 Outbox 保留决定

本节取代前文“keep 不能跳过租户表”及 Outbox 必须逐行删除的旧说明。每个服务继续在自己的 `tenant-remove-rules.properties` 中维护精确表名 `表名=keep`
，该配置即整表保留白名单，不再新增第二份名单。优先级为平台保护表/keep、显式归属规则、tenant_id/org_id 自动识别；即使有租户列，白名单表也不进入归属检查、主键/资源快照、删除及残留校验。未列入白名单的未知表仍阻断，不按名称前缀放行；数据库没有的规则条目不生成删除计划。

按用户明确决定，ERP、邮件、聊天中的 `outbox_message=keep` 保留全部消息正文；WMS、Risk 当前没有该表的规则，不额外扩大保留范围。此次开发库只读检查，现有 keep 表未发现
tenant_id/org_id，未发现外键约束；将来新白名单表含租户列时仍明确保留。保留子表如果通过外键引用待删除父表，预检保守阻断，并显示实际数据库和父子表，需先审阅保留边界。

尚未生成任何快照的 PREPARING 任务可沿用既有刷新机制更新计划。已有快照的任务不重写计划：生成快照、每个删除批次（含 DELETING）、复核、资源清单及 finish 都检查旧计划是否包含当前保留表，冲突即停止，不能手改断点跳过。已被旧版本删除的数据不会恢复；全部
Pod 须加载一致规则和新共享核心，滚动更新期间先暂停任务执行。

保留数据库表是本次明确的清理范围例外，不等于 Broker 中消息及副本已回收，也不会自动改变 FILES/MQ/DATABASE/BACKUP 回执协议。真实执行器须区分保留消息正文与待清理消息；不能把含保留数据的“全租户零残留”证明提交为成功。Outbox
补偿投递与消费回写仍受停写/排空协议约束，必须防止清理后旧消息重建业务数据。

验证范围：规则重复键/精确命名、三服务 Outbox 保留、五服务白名单入口、旧计划检查调用顺序及 Java 语法静态检查；未编译、部署、调用清理任务或写入数据库。

## 2026-11-06 当前方案：禁用登录、撤销在线会话后自动清理

按用户最新决定，取消“后台任务、生产者、消费者及回调全部停写”的执行前提；不会给这些入口增加冻结拦截。以下说明取代旧版 QUIESCENCE 停写协议，表归属、白名单和外部实际回收要求仍保留。

1. ERP start 在同一数据库事务中锁定租户、设置 is_enabled=1 并建立任务。已有 LoginFilter、服务间 Token 查询、身份切换及 Agent 认证仍实时校验主库；AuthenticationSessionService.signSession
   补充同一租户共享行锁及声明式事务，覆盖钉钉共用的会话签发。
2. 五服务完成 prepare 后，ERP 自动进入 WAITING_LOGIN/LOGIN_REVOKING。TenantRemoveLoginService 沿用认证缓存的 Redis：通过迭代 SCAN 遍历 ACCESS_USER/SIMPLE_USER，按缓存对象的当前 tenantId 精确撤销该 Token
   的两类身份缓存、检查登录凭证及续期键，不按共享 accountId 踢出其他租户。清除本租户在线统计；用户到 Token 的旧索引不再能恢复有效会话，最终缓存实回收仍属于 CACHE/SESSIONS 证明。
   Redis 中另保留平台最小禁用标记 `tenant:remove:login-blocked:<tenantId>`，不存 Token 或会话正文。先设置标记再撤销缓存，聊天认证及长连接同时检查此标记，防止禁用前已在途的续期请求晚写缓存后恢复连接。该标记与保留的租户禁用状态/控制审计同属平台登录保护，CACHE
   回收执行器不得清除此命名空间；不整账号撤销其他租户的 Agent API Key。

3. 任一 Redis 操作抛异常或批量删除失败则任务 FAILED，保持禁用且不跨越屏障；重试复用原任务并先重新撤销，不能跳过。全部撤销完成后，独立声明式事务 TaskStore 再核验租户确已禁用，固化屏障并恢复
   RUNNING，自动生成五库主键快照。
4. 兼容既有 WAITING_QUIESCENCE 且尚无快照的 8% 任务：新调度器直接执行上述真实登录撤销，不需要重建任务、手改状态或提交假回执。已有快照/删除断点的计划不改写，白名单冲突仍失败。发布前暂停所有 ERP
   协调器，统一更新共享核心和五服务后再恢复调度，防止协议混用。
5. Worker 请求/资源 scope 明确使用 loginBlockedAt，scope 的请求时间为 loginRequestedAt。数据库沿用旧列 quiesced_at/freeze_requested_at 存储登录屏障及请求时间，不增加列、不要求在线 DDL；旧列名不表示实际后台停写。五个
   Worker 仍检查不可变屏障并等待该时间之前已开始的数据库事务排空，ERP 再核对组织范围。这不能阻止之后的后台写入。
6. 聊天 WebSocket：只为经 Token 认证的前端连接记录服务端 LOGIN_TOKEN 属性，Node 设备连接不登记。撤销后拒绝业务入站帧和出站推送，各 Pod 每五秒启动一次失效连接检查并服务端关闭；不等待用户自行刷新或重新连接。正常关闭及异常建连均移除本地连接引用。
7. 管理前端显示“正在撤销租户登录会话”，自动轮询 WAITING_LOGIN；删除确认文案同时说明保留租户主记录。Manager 的命令凭证、权限、接口及其他租户会话保持原设计。

receipt 不再接受 QUIESCENCE；资源专用凭证仍只用于 FILES/CACHE/INDEX/SESSIONS/MQ/MANAGER 以及 DATABASE/BACKUP 真实回执。前置撤销登录不会自动补 SESSIONS 回执，也不会让 95%/99% 的等待自行成功；仍需真实执行器核对资源/副本/备份。

**当前能力边界：**仅保证目标租户认证会话失效及禁止重新登录。正在执行的请求、后台任务、邮件同步、消息、回调及外部直写并未整体停止；晚到数据可能导致残留校验失败，也可能在检查后重建数据。保留的 outbox_message
仍可能被投递，不能宣称系统级停写或绝对无残留。未来若恢复严格全链路保证，必须另接真实后台冻结及排空机制，不能把本次登录屏障当作其证明。

本轮仅做 Java/前端语法、状态推进/失败回退/归属边界及协议静态检查；未执行编译、Redis 撤销、服务重启、清理重试、在线 DDL 或数据库删除。

### 本轮验证证据

25 个 Java 文件通过 AST 语法与调用顺序/状态/字段契约检查；实际执行管理前端组件脚本，覆盖 WAITING_LOGIN 文案与 10 秒轮询、RUNNING 的 2 秒轮询、资源/存储等待以及失败/成功停止。开发库只读核对五库 quiesced_at
及 ERP 任务列可复用；没有执行 Redis 删除或任务推进。
仅对照官方接口核对现有依赖
API：[Redisson RKeys](https://javadoc.io/static/org.redisson/redisson/3.23.5/org/redisson/api/RKeys.html)、[Spring SimpMessageHeaderAccessor](https://docs.spring.io/spring-framework/docs/5.3.39/javadoc-api/org/springframework/messaging/simp/SimpMessageHeaderAccessor.html)
。这些检查不能代替隔离环境中的多端/多租户实际登录与长连接演练。
