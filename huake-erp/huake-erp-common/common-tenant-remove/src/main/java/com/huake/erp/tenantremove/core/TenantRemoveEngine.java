package com.huake.erp.tenantremove.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 五个服务共用的物理清理引擎；事务由调用方声明式管理，本类不提交或修改连接事务状态。
 * 清理范围内新增 tenant_id 表自动纳入，无归属表必须在服务资源中明确配置。
 *
 * @author sunxk
 * @since 2026-11-05
 */
public final class TenantRemoveEngine {
    /**
     * 仅记录保留数据的库表和主键示例，不记录业务正文。
     */
    private static final Logger LOGGER = Logger.getLogger(TenantRemoveEngine.class.getName());
    /**
     * 单次业务删除的行数上限，主键仅保留在当前事务内存中。
     */
    public static final int BATCH_SIZE = 500;
    /** 无逐行快照协议，旧任务必须先完成或按发布说明迁移。 */
    private static final String PLAN_FORMAT = "stream-v1\n";
    /** 从服务端固定归属 SQL 中提取先子后父的依赖。 */
    private static final Pattern TABLE_REFERENCE = Pattern.compile(
            "(?i)\\b(?:FROM|JOIN)\\s+`?([a-zA-Z_][a-zA-Z0-9_]*)`?");
    /**
     * 外部删除按小页调用，控制单次调用的存储请求数量。
     */
    private static final int RESOURCE_PAGE_SIZE = 25;
    /**
     * 平台最小登录禁用标记；阻止在途续期重新写入旧缓存后恢复前端长连接，不包含会话正文。
     */
    public static final String LOGIN_BLOCK_PREFIX = "tenant:remove:login-blocked:";
    /**
     * 平台控制表永远不能作为租户业务数据清理。
     */
    private static final Set<String> CONTROL_TABLES = Set.of(
            "sys_tenant_remove_job", "sys_tenant_remove_step", "sys_tenant_remove_receipt");
    /**
     * 数值主键按 DECIMAL 绑定，避免大整数经浮点转换丢失精度。
     */
    private static final Set<String> NUMERIC_TYPES = Set.of(
            "tinyint", "smallint", "mediumint", "int", "bigint", "decimal", "numeric");
    /**
     * 字符及时间主键可无损按文本绑定；二进制或浮点主键须先扩展专用编码。
     */
    private static final Set<String> TEXT_KEY_TYPES = Set.of("char", "varchar", "date", "datetime", "timestamp", "time", "year", "enum", "set");
    /**
     * 本服务维护的整表保留白名单与间接归属规则。
     */
    private final Properties rules = new Properties();
    /**
     * 本服务的整表保留白名单，包括已确认保留的业务表；不支持前缀或通配符。
     */
    private final Set<String> preserved = new HashSet<>();
    /**
     * 服务端决定的额外保留范围；默认不自动忽略，不能由清理请求修改。
     */
    private final Predicate<String> ignoredTables;
    /**
     * 资源回收清单中的所属服务。
     */
    private final String service;

    /**
     * 服务启动时加载本服务已审阅的保留白名单和间接归属规则。
     */
    public TenantRemoveEngine(String service, ClassLoader loader) throws IOException {
        this(service, loader, table -> false);
    }

    /**
     * 服务可根据实体映射等固定信息缩小清理范围，后续资源读取和删除共用该范围。
     */
    public TenantRemoveEngine(String service, ClassLoader loader, Predicate<String> ignoredTables) throws IOException {
        this.service = service;
        this.ignoredTables = Objects.requireNonNull(ignoredTables, "缺少租户清理表范围判断");
        try (InputStream input = Objects.requireNonNull(loader.getResourceAsStream("tenant-remove-rules.properties"),
                "缺少租户清理归属规则文件 tenant-remove-rules.properties")) {
            // 规则文件统一 UTF-8，避免今后增加中文 SQL 字面量时被 Properties 默认编码误读。
            rules.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        for (String table : rules.stringPropertyNames()) {
            name(table);
            if ("keep".equals(rules.getProperty(table))) {
                preserved.add(table);
            }
        }
        preserved.addAll(CONTROL_TABLES);
        if ("erp".equals(service)) {
            preserved.add("sys_tenant");
        }
    }

    /**
     * 专用共享凭证不允许为空，比较时不泄露前缀匹配时间。
     */
    public static void authorize(String configured, String supplied) {
        if (configured == null || configured.length() < 32 || supplied == null
                || !MessageDigest.isEqual(configured.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new SecurityException("租户清理服务凭证校验失败，请检查凭证是否已配置且长度不少于 32 个字符");
        }
    }

    /**
     * 创建不可变计划；归属不明记录保留，清理表缺少唯一主键等结构问题在删除前失败。
     */
    public TenantRemoveProgress prepare(Connection connection, TenantRemoveRequest request) throws SQLException {
        request.validate();
        // 不锁不存在的任务行，避免多个实例先持有同一间隙锁、再并发插入时死锁。
        Map<String, Object> existing = task(connection, request.getTaskId(), false);
        if (existing != null) {
            existing = requiredTask(connection, request);
            if (!"SUCCEEDED".equals(existing.get("state"))) {
                // PREPARING 尚未删除业务数据，先按新保留范围刷新；已执行计划仍须严格拦截。
                refreshUnstartedPlan(connection, request, existing);
                checkedPlan(connection, request, (String) task(connection, request.getTaskId(), false).get("plan"));
            }
            return progress(task(connection, request.getTaskId(), false));
        }
        List<TenantRemoveTable> plan = plan(connection, request);
        String encoded = encodePlan(plan);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sys_tenant_remove_step(task_id,tenant_id,org_ids,state,plan,prepare_step,delete_step,total_steps)"
                        + " VALUES(?,?,?,'PREPARING',?,0,0,?) ON DUPLICATE KEY UPDATE task_id=task_id")) {
            statement.setString(1, request.getTaskId());
            statement.setLong(2, request.getTenantId());
            statement.setString(3, scope(request));
            statement.setString(4, encoded);
            statement.setInt(5, plan.size());
            statement.executeUpdate();
        }
        // 并发创建只复用获胜事务的记录，绝不覆盖原计划；租户唯一键冲突也不能接管别的任务。
        Map<String, Object> created = task(connection, request.getTaskId(), true);
        if (created == null) {
            throw new TenantRemoveDiagnosticException("该租户已有其他清理任务，已停止创建，请继续原任务");
        }
        sameScope(created, request);
        if (!"SUCCEEDED".equals(created.get("state"))) {
            checkedPlan(connection, request, (String) created.get("plan"));
        }
        return progress(created);
    }

    /**
     * 尚未就绪的任务允许按修正后的规则重新生成表计划。
     */
    private void refreshUnstartedPlan(Connection connection, TenantRemoveRequest request, Map<String, Object> existing) throws SQLException {
        if (!"PREPARING".equals(existing.get("state"))) {
            return;
        }
        List<TenantRemoveTable> current = plan(connection, request);
        if (current.equals(decodePlan((String) existing.get("plan")))) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE sys_tenant_remove_step SET plan=?,total_steps=?,updated_at=CURRENT_TIMESTAMP WHERE task_id=?")) {
            statement.setString(1, encodePlan(current));
            statement.setInt(2, current.size());
            statement.setString(3, request.getTaskId());
            statement.executeUpdate();
        }
    }

    /**
     * 仅在本库尚未开始删除时补入新增表；原表任何定义变化仍拒绝，由协调器补做资源清理后恢复。
     */
    public TenantRemoveProgress refreshBeforeDelete(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> existing = requiredTask(connection, request);
        if (!"READY".equals(existing.get("state"))) {
            return progress(existing);
        }
        if (number(existing, "delete_step") != 0 || number(existing, "verify_step") != 0
                || number(existing, "final_check_started") != 0) {
            throw new TenantRemoveDiagnosticException("本库已有删除或校验断点，不能重新生成清理计划");
        }
        List<TenantRemoveTable> original = decodePlan((String) existing.get("plan"));
        List<TenantRemoveTable> current = plan(connection, request);
        if (original.equals(current)) {
            return progress(existing);
        }
        Map<String, TenantRemoveTable> currentTables = current.stream()
                .collect(Collectors.toMap(TenantRemoveTable::name, table -> table));
        if (original.stream().anyMatch(table -> !table.equals(currentTables.get(table.name())))
                || current.size() <= original.size()) {
            throw new TenantRemoveDiagnosticException("原有表范围或定义发生变化，不能自动更新清理计划；"
                    + planChanges(database(connection), original, current));
        }
        // 全部原表保持不变且尚无删除断点，才允许补入已通过当前归属及外键检查的新增表。
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE sys_tenant_remove_step SET plan=?,total_steps=?,prepare_step=?,updated_at=CURRENT_TIMESTAMP"
                        + " WHERE task_id=? AND state='READY' AND delete_step=0 AND verify_step=0 AND final_check_started=0")) {
            statement.setString(1, encodePlan(current));
            statement.setInt(2, current.size());
            statement.setInt(3, current.size());
            statement.setString(4, request.getTaskId());
            if (statement.executeUpdate() != 1) {
                throw new TenantRemoveDiagnosticException("更新清理计划时本库状态已变化，请重新查询原任务");
            }
        }
        return progress(task(connection, request.getTaskId(), false));
    }

    /**
     * 固化 ERP 登录撤销屏障；旧存储列 quiesced_at 继续使用，不表示后台已停写。
     */
    public void confirmLoginBlocked(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> task = requiredTask(connection, request);
        if (request.getLoginBlockedAt() == null) {
            throw new IllegalStateException("尚未完成禁用登录及撤销会话，不能开始清理");
        }
        Instant cutoff = Instant.parse(request.getLoginBlockedAt()).truncatedTo(ChronoUnit.MICROS);
        Timestamp stored = (Timestamp) task.get("quiesced_at");
        if (cutoff.isBefore(((Timestamp) task.get("created_at")).toInstant())
                || cutoff.isAfter(Instant.now().plusSeconds(5))
                || stored != null && !stored.toInstant().equals(cutoff)) {
            throw new IllegalStateException("登录撤销屏障时间无效或已发生变更");
        }
        if (stored == null) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE sys_tenant_remove_step SET quiesced_at=? WHERE task_id=?")) {
                statement.setTimestamp(1, Timestamp.from(cutoff));
                statement.setString(2, request.getTaskId());
                statement.executeUpdate();
            }
        }
    }

    /**
     * 登录撤销及旧事务排空后确认不可变计划，不生成逐行快照。
     */
    public TenantRemoveProgress confirmPlanReady(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> task = requiredTask(connection, request);
        if (!"PREPARING".equals(task.get("state"))) {
            return progress(task);
        }
        refreshUnstartedPlan(connection, request, task);
        task = task(connection, request.getTaskId(), false);
        List<TenantRemoveTable> plan = checkedPlan(connection, request, (String) task.get("plan"));
        update(connection, request.getTaskId(), "READY", plan.size(), 0);
        return progress(task(connection, request.getTaskId(), false));
    }

    /**
     * 按归属谓词取一批主键并删除，业务记录及表断点在同一事务提交。
     */
    public TenantRemoveProgress deleteBatch(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> task = requiredTask(connection, request);
        if (!Set.of("READY", "DELETING").contains(task.get("state"))) {
            return progress(task);
        }
        List<TenantRemoveTable> plan = checkedPlan(connection, request, (String) task.get("plan"));
        int index = number(task, "delete_step");
        if ("READY".equals(task.get("state"))) {
            requireCurrentPlan(connection, request, plan, "开始删除前");
        }
        int emptyTables = 0;
        while (index < plan.size() && emptyTables++ < 50) {
            TenantRemoveTable table = plan.get(index);
            verifyDependents(connection, table, plan);
            if (table.keys().isEmpty()) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM " + quote(table.name()) + " WHERE " + table.predicate() + " LIMIT " + BATCH_SIZE)) {
                    if (statement.executeUpdate() == 0) {
                        index++;
                        continue;
                    }
                }
            } else {
                List<TenantRemoveRow> rows = new ArrayList<>();
                String keys = table.keys().stream().map(TenantRemoveEngine::quote).collect(Collectors.joining(","));
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT " + keys + " FROM " + quote(table.name()) + " WHERE " + table.predicate()
                                + " ORDER BY " + keys + " LIMIT " + BATCH_SIZE + " FOR UPDATE");
                     ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        List<String> values = new ArrayList<>();
                        for (int key = 1; key <= table.keys().size(); key++) {
                            values.add(result.getString(key));
                        }
                        rows.add(new TenantRemoveRow(values));
                    }
                }
                if (rows.isEmpty()) {
                    index++;
                    continue;
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM " + quote(table.name()) + " WHERE " + keysCondition(table, rows))) {
                    bindKeys(statement, table, rows);
                    statement.executeUpdate();
                }
            }
            break;
        }
        update(connection, request.getTaskId(), index == plan.size() ? "DATABASE_DONE" : "DELETING",
                number(task, "prepare_step"), index);
        return progress(task(connection, request.getTaskId(), false));
    }

    /**
     * 删除父记录前复查所有已清理子表，防止晚到明细失去归属依据。
     */
    private static void verifyDependents(Connection connection, TenantRemoveTable parent,
                                         List<TenantRemoveTable> plan) throws SQLException {
        for (TenantRemoveTable child : plan) {
            if (!child.name().equals(parent.name()) && references(child.predicate()).contains(parent.name())) {
                requireEmpty(connection, child);
            }
        }
    }

    /**
     * 检查当前归属范围是否仍有业务记录。
     */
    private static void requireEmpty(Connection connection, TenantRemoveTable table) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM " + quote(table.name()) + " WHERE " + table.predicate() + " LIMIT 1");
             ResultSet result = statement.executeQuery()) {
            if (result.next()) {
                throw diagnostic(connection, table.name(), "仍存在目标租户数据，请检查后台写入后继续原任务");
            }
        }
    }

    /**
     * 逐表校验归属范围，删除子表时已在父记录存在期间完成子表检查。
     */
    public TenantRemoveProgress verify(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> task = requiredTask(connection, request);
        if ("VERIFIED".equals(task.get("state"))) {
            return progress(task);
        }
        if (!"DATABASE_DONE".equals(task.get("state"))) {
            throw new IllegalStateException("数据库记录尚未全部清理完成");
        }
        List<TenantRemoveTable> plan = checkedPlan(connection, request, (String) task.get("plan"));
        int index = number(task, "verify_step");
        if (index == 0) {
            requireCurrentPlan(connection, request, plan, "清理期间");
        }
        int end = Math.min(plan.size(), index + 50);
        while (index < end) {
            requireEmpty(connection, plan.get(index++));
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE sys_tenant_remove_step SET verify_step=?,state=?,updated_at=CURRENT_TIMESTAMP WHERE task_id=?")) {
            statement.setInt(1, index);
            statement.setString(2, index == plan.size() ? "VERIFIED" : "DATABASE_DONE");
            statement.setString(3, request.getTaskId());
            statement.executeUpdate();
        }
        return progress(task(connection, request.getTaskId(), false));
    }

    /**
     * 从尚未删除的业务表读取资源定位字段，游标为表下标及实际主键。
     */
    public TenantRemoveResourcePage resources(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> task = requiredTask(connection, request);
        if (!"READY".equals(task.get("state"))) {
            throw new IllegalStateException("资源必须在数据库删除前完成清理");
        }
        List<TenantRemoveTable> tables = checkedPlan(connection, request, (String) task.get("plan")).stream()
                .filter(table -> !table.payloadColumns().isEmpty()
                        || Set.of("sys_user", "sys_account", "sys_organization", "account",
                        "mail_account", "mail_info", "mail_read_status").contains(table.name()))
                .sorted(Comparator.comparingInt((TenantRemoveTable table) ->
                        Set.of("account", "mail_account").contains(table.name()) ? 0 : 1)
                        .thenComparing(TenantRemoveTable::name))
                .toList();
        int index = 0;
        String keyCursor = null;
        if (request.getCursor() != null) {
            String[] parts = request.getCursor().split("/", 2);
            if (parts.length != 2 || !parts[0].matches("[0-9]{1,6}")) {
                throw new IllegalArgumentException("资源游标格式无效");
            }
            index = Integer.parseInt(parts[0]);
            keyCursor = parts[1];
            if (index >= tables.size()) {
                throw new IllegalArgumentException("资源游标超出当前计划");
            }
        }
        List<TenantRemoveResource> resources = new ArrayList<>();
        while (index < tables.size()) {
            TenantRemoveTable table = tables.get(index);
            List<String> selected = new ArrayList<>(table.keys());
            selected.addAll(table.payloadColumns());
            String keys = table.keys().stream().map(TenantRemoveEngine::quote).collect(Collectors.joining(","));
            String placeholders = table.keys().stream().map(key -> "?").collect(Collectors.joining(","));
            String sql = "SELECT " + selected.stream().map(TenantRemoveEngine::quote).collect(Collectors.joining(","))
                    + " FROM " + quote(table.name()) + " WHERE (" + table.predicate() + ")"
                    + (keyCursor == null ? "" : " AND (" + keys + ") > (" + placeholders + ")")
                    + " ORDER BY " + keys + " LIMIT " + (RESOURCE_PAGE_SIZE - resources.size());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (keyCursor != null) {
                    List<String> values = decodeValues(keyCursor);
                    if (values.size() != table.keys().size()) {
                        throw new IllegalArgumentException("资源游标主键数量无效");
                    }
                    bindKeys(statement, table, List.of(new TenantRemoveRow(values)));
                }
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        List<String> values = new ArrayList<>();
                        for (int key = 1; key <= table.keys().size(); key++) {
                            values.add(result.getString(key));
                        }
                        Map<String, String> payload = new LinkedHashMap<>();
                        for (int column = 0; column < table.payloadColumns().size(); column++) {
                            payload.put(table.payloadColumns().get(column), result.getString(table.keys().size() + column + 1));
                        }
                        keyCursor = encodeValues(values);
                        resources.add(new TenantRemoveResource(service, table.name(), hashKey(keyCursor), values, payload));
                    }
                }
            }
            if (resources.size() == RESOURCE_PAGE_SIZE) {
                return new TenantRemoveResourcePage(resources, index + "/" + keyCursor, true);
            }
            index++;
            keyCursor = null;
        }
        return new TenantRemoveResourcePage(resources, null, false);
    }

    /**
     * 再次复核后清空计划与组织范围并完成本服务。
     */
    public void finish(Connection connection, TenantRemoveRequest request) throws SQLException {
        Map<String, Object> task = requiredTask(connection, request);
        if ("SUCCEEDED".equals(task.get("state"))) {
            return;
        }
        checkedPlan(connection, request, (String) task.get("plan"));
        // 直接清理资源后再完整校验一次，期间出现数据库残留则报告失败。
        if ("VERIFIED".equals(task.get("state")) && number(task, "final_check_started") == 0) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE sys_tenant_remove_step SET state='DATABASE_DONE',verify_step=0,verify_cursor=NULL,"
                            + "final_check_started=1 WHERE task_id=?")) {
                statement.setString(1, request.getTaskId());
                statement.executeUpdate();
            }
            return;
        }
        if ("DATABASE_DONE".equals(task.get("state")) && number(task, "final_check_started") == 1) {
            verify(connection, request);
            return;
        }
        if (!"VERIFIED".equals(task.get("state"))) {
            throw new IllegalStateException("必须先完成租户数据残留校验");
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE sys_tenant_remove_step SET state='SUCCEEDED',plan='',org_ids='',updated_at=CURRENT_TIMESTAMP WHERE task_id=?")) {
            statement.setString(1, request.getTaskId());
            statement.executeUpdate();
        }
    }

    /**
     * 优先排除保留白名单，再通过实时元数据和明确关系自动覆盖待清理租户表。
     */
    private List<TenantRemoveTable> plan(Connection connection, TenantRemoveRequest request) throws SQLException {
        String database = database(connection);
        Map<String, List<String>> columns = new LinkedHashMap<>();
        Map<String, List<String>> primaryKeys = new HashMap<>();
        Set<String> numeric = new HashSet<>();
        Set<String> supportedKeys = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT c.TABLE_NAME,c.COLUMN_NAME,c.DATA_TYPE,c.COLUMN_KEY FROM information_schema.COLUMNS c"
                        + " JOIN information_schema.TABLES t ON c.TABLE_SCHEMA=t.TABLE_SCHEMA AND c.TABLE_NAME=t.TABLE_NAME"
                        + " WHERE c.TABLE_SCHEMA=DATABASE() AND t.TABLE_TYPE='BASE TABLE' ORDER BY c.TABLE_NAME,c.ORDINAL_POSITION");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                String table = name(result.getString(1));
                String column = name(result.getString(2));
                columns.computeIfAbsent(table, key -> new ArrayList<>()).add(column);
                if ("PRI".equals(result.getString(4))) {
                    primaryKeys.computeIfAbsent(table, key -> new ArrayList<>()).add(column);
                }
                if (NUMERIC_TYPES.contains(result.getString(3))) {
                    numeric.add(table + "." + column);
                }
                if (NUMERIC_TYPES.contains(result.getString(3)) || TEXT_KEY_TYPES.contains(result.getString(3))) {
                    supportedKeys.add(table + "." + column);
                }
            }
        }
        if (columns.isEmpty()) {
            throw new TenantRemoveDiagnosticException("无法读取数据库表结构，请检查数据库连接及元数据访问权限，数据库：" + database);
        }
        Set<String> retainedParents = retainedParents(connection, database, request);
        List<TenantRemoveTable> plan = new ArrayList<>();
        List<String> unknown = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : columns.entrySet()) {
            String table = entry.getKey();
            // 保留范围先于归属和主键检查，备份表缺主键也不会误入清理计划。
            if (isPreserved(table)) {
                continue;
            }
            if (retainedParents.contains(table)) {
                LOGGER.warning("保留表通过外键依赖该父表，已整表保留，不参与租户清理，数据表：" + database + "." + table);
                continue;
            }
            String predicate;
            try {
                predicate = predicate(table, columns, request, new LinkedHashSet<>());
                if (ownerRule(rules.getProperty(table, ""))) {
                    reportRetainedOwners(connection, table, ruleSql(table, request), primaryKeys.getOrDefault(table, List.of()));
                }
            } catch (IllegalStateException ex) {
                unknown.add(database + "." + table + "：" + ex.getMessage());
                continue;
            }
            List<String> keys = primaryKeys.get(table);
            if (keys == null || keys.isEmpty()) {
                if (!rules.getProperty(table, "").startsWith("direct:")
                        && !rules.getProperty(table, "").startsWith("direct-owner:")) {
                    unknown.add(database + "." + table + "：缺少真实主键或已审阅的直接归属规则");
                    continue;
                }
                keys = List.of();
            }
            if (keys.stream().anyMatch(key -> !supportedKeys.contains(table + "." + key))) {
                unknown.add(database + "." + table + "：不支持当前主键类型的编码方式");
                continue;
            }
            List<String> payload = List.of();
            if (Set.of("sys_file", "file").contains(table)) {
                payload = List.of("file_storage_path", "file_source_type", "md5_code", "file_path");
            } else if ("mail_content".equals(table) && entry.getValue().contains("oss_path")) {
                payload = List.of("oss_path", "storage_type");
            } else if ("mail".equals(service) && "mail_sync_process".equals(table)) {
                // 同步过程中暂存的 EML 对象必须先记录位置，删除数据库行后仍能实际回收。
                payload = List.of("oss_key");
            } else if ("chat".equals(service) && "account".equals(table)) {
                payload = List.of("auth_key", "account_no", "device_ip", "device_port", "device_instance_id");
            } else if ("erp".equals(service) && "sys_account".equals(table)) {
                payload = List.of("account_avatar_id", "electronic_signature");
            }
            if (!entry.getValue().containsAll(payload)) {
                throw diagnostic(connection, table, "缺少资源定位字段");
            }
            if (keys.isEmpty() && !payload.isEmpty()) {
                throw diagnostic(connection, table, "资源数据表必须具有真实主键");
            }
            plan.add(new TenantRemoveTable(table, predicate, keys,
                    keys.stream().map(key -> numeric.contains(table + "." + key) ? Types.DECIMAL : Types.VARCHAR).toList(), payload));
        }
        if (!unknown.isEmpty()) {
            throw new TenantRemoveDiagnosticException("以下数据表无法安全纳入租户清理计划：" + String.join("；", unknown));
        }
        if (plan.isEmpty()) {
            throw new IllegalStateException("未找到可清理的租户数据表");
        }
        // 外键真实依赖参与排序，数据库始终保持外键检查开启。
        Set<String> deleting = plan.stream().map(TenantRemoveTable::name).collect(Collectors.toSet());
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT TABLE_NAME,REFERENCED_TABLE_NAME,DELETE_RULE FROM information_schema.REFERENTIAL_CONSTRAINTS"
                        + " WHERE CONSTRAINT_SCHEMA=DATABASE() AND UNIQUE_CONSTRAINT_SCHEMA=DATABASE()");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                if (deleting.contains(result.getString(2)) && !Set.of("NO ACTION", "RESTRICT").contains(result.getString(3))) {
                    // 数据库级联可能触及未纳入目标租户快照的子行，不能绕过归属校验。
                    throw diagnostic(connection, result.getString(1), "存在未经归属审阅的级联外键");
                }
            }
        }
        Map<String, Set<String>> children = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT TABLE_NAME,REFERENCED_TABLE_NAME FROM information_schema.KEY_COLUMN_USAGE"
                        + " WHERE TABLE_SCHEMA=DATABASE() AND REFERENCED_TABLE_SCHEMA=DATABASE()");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                children.computeIfAbsent(result.getString(2), key -> new HashSet<>()).add(result.getString(1));
            }
        }
        for (TenantRemoveTable table : plan) {
            for (String parent : references(table.predicate())) {
                if (!parent.equals(table.name()) && deleting.contains(parent)) {
                    children.computeIfAbsent(parent, key -> new HashSet<>()).add(table.name());
                }
            }
        }
        plan.sort(Comparator.comparing(TenantRemoveTable::name));
        List<TenantRemoveTable> ordered = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        for (TenantRemoveTable table : plan) {
            order(table, plan, children, visited, new HashSet<>(), ordered, database);
        }
        return ordered;
    }

    /**
     * 从执行清理的同一连接读取实际选中的数据库，不依赖配置中的逻辑服务名。
     */
    private static String database(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT DATABASE()");
             ResultSet result = statement.executeQuery()) {
            if (!result.next() || result.getString(1) == null || result.getString(1).isBlank()) {
                throw new TenantRemoveDiagnosticException("当前清理连接未选择数据库，请检查数据源配置");
            }
            return result.getString(1);
        }
    }

    /**
     * 库表名称只参与诊断展示，不拼入业务删除 SQL。
     */
    private static TenantRemoveDiagnosticException diagnostic(Connection connection, String table, String reason) throws SQLException {
        return new TenantRemoveDiagnosticException(reason + "，数据表：" + database(connection) + "." + table);
    }

    /**
     * 显式 keep 和服务端自动忽略同时生效，已有计划也不能绕过新保留范围。
     */
    private boolean isPreserved(String table) {
        return preserved.contains(table) || ignoredTables.test(table);
    }

    /**
     * 保留子表依赖向父表传播；仅无目标租户引用且外键禁止级联时允许清理本库父表。
     */
    private Set<String> retainedParents(Connection connection, String database, TenantRemoveRequest request) throws SQLException {
        Map<String, Set<String>> parents = new LinkedHashMap<>();
        Set<String> retained = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT r.CONSTRAINT_SCHEMA,r.TABLE_NAME,r.REFERENCED_TABLE_NAME,r.CONSTRAINT_NAME,r.DELETE_RULE,"
                        + "EXISTS(SELECT 1 FROM information_schema.COLUMNS c WHERE c.TABLE_SCHEMA=DATABASE()"
                        + " AND c.TABLE_NAME=r.REFERENCED_TABLE_NAME AND c.COLUMN_NAME='tenant_id')"
                        + " FROM information_schema.REFERENTIAL_CONSTRAINTS r WHERE r.UNIQUE_CONSTRAINT_SCHEMA=DATABASE()");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                String parent = name(result.getString(3));
                if (!database.equals(result.getString(1))) {
                    // 其他数据库中的子表不属于本次计划，不能因删除本库父表而改动它。
                    retained.add(parent);
                    continue;
                }
                String rule = rules.getProperty(parent);
                if (result.getBoolean(6) && (rule == null || "tenant".equals(rule))
                        && Set.of("NO ACTION", "RESTRICT").contains(result.getString(5))
                        && !hasTenantReferences(connection, request, database,
                        name(result.getString(2)), parent, result.getString(4))) {
                    // 只读确认当前无引用；后续新增引用仍由 RESTRICT/NO ACTION 拒绝，绝不级联删除子行。
                    continue;
                }
                parents.computeIfAbsent(name(result.getString(2)), key -> new HashSet<>()).add(parent);
            }
        }
        boolean changed;
        do {
            changed = false;
            for (Map.Entry<String, Set<String>> entry : parents.entrySet()) {
                if (isPreserved(entry.getKey()) || retained.contains(entry.getKey())) {
                    changed |= retained.addAll(entry.getValue());
                }
            }
        } while (changed);
        return retained;
    }

    /**
     * 按完整外键列检查目标租户是否被子表引用；不按子表租户猜归属，也不改动子表。
     */
    private static boolean hasTenantReferences(Connection connection, TenantRemoveRequest request,
                                               String database, String child, String parent, String constraint) throws SQLException {
        List<String> joins = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COLUMN_NAME,REFERENCED_COLUMN_NAME FROM information_schema.KEY_COLUMN_USAGE"
                        + " WHERE CONSTRAINT_SCHEMA=? AND TABLE_NAME=? AND CONSTRAINT_NAME=?"
                        + " AND REFERENCED_TABLE_SCHEMA=? AND REFERENCED_TABLE_NAME=? ORDER BY ORDINAL_POSITION")) {
            statement.setString(1, database);
            statement.setString(2, child);
            statement.setString(3, constraint);
            statement.setString(4, database);
            statement.setString(5, parent);
            try (ResultSet columns = statement.executeQuery()) {
                while (columns.next()) {
                    joins.add("tenant_remove_fk_child." + quote(columns.getString(1))
                            + "=" + quote(parent) + "." + quote(columns.getString(2)));
                }
            }
        }
        if (joins.isEmpty()) {
            throw diagnostic(connection, parent, "无法读取保留子表的完整外键字段，已停止清理");
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM " + quote(parent) + " JOIN " + quote(child) + " tenant_remove_fk_child ON "
                        + String.join(" AND ", joins) + " WHERE " + tenantPredicate(parent, request) + " LIMIT 1");
             ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }

    /**
     * 父子关联仅由服务端资源声明，递归继承父表归属，支持多级明细。
     */
    private String predicate(String table, Map<String, List<String>> columns, TenantRemoveRequest request,
                             Set<String> visiting) {
        if (!visiting.add(table) || !columns.containsKey(table)) {
            throw new IllegalStateException("租户归属关联关系无效，数据表：" + table);
        }
        String rule = rules.getProperty(table);
        if ("tenant".equals(rule) && !columns.get(table).contains("tenant_id")) {
            throw new IllegalStateException("显式 tenant 清理规则要求数据表具有 tenant_id 字段");
        }
        if (rule != null && ownerRule(rule)) {
            // 按规范租户 ID 的字节精确匹配，NULL、冲突和异常文本一律不删，禁止隐式数字转换。
            return ownerPredicate(table, request);
        }
        if (rule != null && (rule.startsWith("where:") || rule.startsWith("direct:"))) {
            return ruleSql(table, request);
        }
        if (columns.get(table).contains("tenant_id")) {
            return tenantPredicate(table, request);
        }
        if (columns.get(table).contains("org_id")) {
            return organizationPredicate(table, request);
        }
        if (rule != null && rule.startsWith("relation:")) {
            String[] relation = rule.substring(9).split(":");
            if (relation.length != 3 || !columns.get(table).contains(relation[0])
                    || !columns.containsKey(relation[1]) || !columns.get(relation[1]).contains(relation[2])) {
                throw new IllegalStateException("租户归属关联字段无效或不存在");
            }
            return quote(table) + "." + quote(relation[0]) + " IN (SELECT " + quote(relation[2]) + " FROM "
                    + quote(relation[1]) + " WHERE " + predicate(relation[1], columns, request, visiting) + ")";
        }
        throw new IllegalStateException("缺少租户归属规则");
    }

    /**
     * 归属表达式返回唯一租户；公共、未知或冲突归属均不能参与删除。
     */
    private static boolean ownerRule(String rule) {
        return rule.startsWith("owner:") || rule.startsWith("direct-owner:");
    }

    /**
     * 不允许异常文本通过数据库隐式转换命中合法租户 ID。
     */
    private String ownerPredicate(String table, TenantRemoveRequest request) {
        return "CAST((" + ruleSql(table, request) + ") AS BINARY)=CAST('" + request.getTenantId() + "' AS BINARY)";
    }

    /**
     * 保留等值索引条件，再精确校验原值，防止 VARCHAR 租户列被隐式转换后误删。
     */
    private static String tenantPredicate(String table, TenantRemoveRequest request) {
        String column = quote(table) + ".tenant_id";
        return column + "=" + request.getTenantId() + " AND CAST(" + column + " AS BINARY)=CAST('"
                + request.getTenantId() + "' AS BINARY)";
    }

    /**
     * 组织列同样保留 IN 索引条件，仅匹配已固定的规范组织 ID。
     */
    private static String organizationPredicate(String table, TenantRemoveRequest request) {
        String column = quote(table) + ".org_id";
        String ids = request.getOrgIds().isEmpty() ? "NULL"
                : request.getOrgIds().stream().map(String::valueOf).collect(Collectors.joining(","));
        String exactIds = request.getOrgIds().isEmpty() ? "NULL"
                : request.getOrgIds().stream().map(id -> "CAST('" + id + "' AS BINARY)").collect(Collectors.joining(","));
        return column + " IN (" + ids + ") AND CAST(" + column + " AS BINARY) IN (" + exactIds + ")";
    }

    /**
     * 展开服务端规则的固定占位符；消息根级租户读取在共享核心保持一致。
     */
    private String ruleSql(String table, TenantRemoveRequest request) {
        String rule = rules.getProperty(table);
        String sql = rule.substring(rule.indexOf(':') + 1);
        if (sql.contains(":outboxTenantId")) {
            sql = sql.replace(":outboxTenantId", outboxTenant(table));
        }
        String orgs = request.getOrgIds().isEmpty() ? "NULL"
                : request.getOrgIds().stream().map(String::valueOf).collect(Collectors.joining(","));
        return sql.replace(":tenantId", String.valueOf(request.getTenantId())).replace(":orgIds", orgs)
                .replace(":taskId", "'" + request.getTaskId() + "'");
    }

    /**
     * 宁可保留归属不明数据，也不猜测所属租户；记录主键示例，删除谓词仅匹配规范的目标 ID。
     */
    private static void reportRetainedOwners(Connection connection, String table, String expression, List<String> keys) throws SQLException {
        String keyColumns = keys.isEmpty() ? "1" : keys.stream().map(TenantRemoveEngine::quote).collect(Collectors.joining(","));
        String sql = "SELECT " + keyColumns + " FROM (SELECT " + keyColumns + ",(" + expression + ") AS tenant_owner FROM " + quote(table)
                + ") ownership_check WHERE tenant_owner IS NULL"
                + " OR CAST(tenant_owner AS CHAR) NOT REGEXP '^(0|[1-9][0-9]{0,18})$'"
                + " OR CAST(tenant_owner AS DECIMAL(20,0))>9223372036854775807 LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet result = statement.executeQuery()) {
            if (result.next()) {
                List<String> locator = new ArrayList<>();
                for (int i = 0; i < keys.size(); i++) {
                    locator.add(keys.get(i) + "=" + result.getString(i + 1));
                }
                LOGGER.warning(diagnostic(connection, table, "归属不明记录已保留，不参与租户清理，请核实历史源数据"
                        + (locator.isEmpty() ? "" : "，主键示例：" + String.join(",", locator))).getMessage());
            }
        }
    }

    /**
     * 六处消息根级字段必须一致且为合法租户 ID；缺失返回 NULL，冲突返回 -1，禁止任取一个。
     */
    private static String outboxTenant(String table) {
        if (!"outbox_message".equals(table)) {
            throw new IllegalStateException("消息租户占位符只能用于 outbox_message");
        }
        List<String> values = new ArrayList<>();
        for (String column : List.of("user_info", "message_body", "system_properties")) {
            for (String field : List.of("tenantId", "tenant_id")) {
                String source = quote(table) + "." + quote(column);
                String extracted = "JSON_EXTRACT(IF(JSON_VALID(" + source + ")," + source + ",'{}'),'$." + field + "')";
                // 旧版 JSON_TABLE 的 JSON null 行为不同；独立存在标志也避免把非法空字符串当成字段缺失。
                String missing = "JSON_TYPE(" + extracted + ")='NULL' OR " + extracted + " IS NULL";
                values.add("JSON_ARRAY(CASE WHEN " + missing + " THEN 0 ELSE 1 END,CASE WHEN " + missing
                        + " THEN '' ELSE JSON_UNQUOTE(" + extracted + ") END)");
            }
        }
        return "(SELECT CASE WHEN COUNT(*)=0 THEN NULL"
                + " WHEN MIN(v.tenant_id REGEXP '^[1-9][0-9]{0,18}$')=1"
                + " AND MAX(CAST(v.tenant_id AS DECIMAL(20,0)))<=9223372036854775807"
                + " AND COUNT(DISTINCT CAST(v.tenant_id AS DECIMAL(20,0)))=1"
                + " THEN MIN(CAST(v.tenant_id AS DECIMAL(20,0))) ELSE -1 END"
                + " FROM JSON_TABLE(JSON_ARRAY(" + String.join(",", values)
                + "),'$[*]' COLUMNS(is_present INT PATH '$[0]',tenant_id VARCHAR(64) PATH '$[1]')) v WHERE v.is_present=1)";
    }

    /**
     * 归属子查询依赖也是删除顺序的一部分，不只依赖数据库外键。
     */
    private static Set<String> references(String predicate) {
        Set<String> tables = new HashSet<>();
        Matcher matcher = TABLE_REFERENCE.matcher(predicate);
        while (matcher.find()) {
            tables.add(matcher.group(1));
        }
        return tables;
    }

    /**
     * 按实际外键依赖先子后父排序，发现环路时停止。
     */
    private static void order(TenantRemoveTable table, List<TenantRemoveTable> plan, Map<String, Set<String>> children,
                              Set<String> visited, Set<String> visiting, List<TenantRemoveTable> ordered, String database) {
        if (visited.contains(table.name())) {
            return;
        }
        if (!visiting.add(table.name())) {
            throw new TenantRemoveDiagnosticException("租户归属或外键存在循环依赖，数据表：" + database + "." + table.name());
        }
        for (TenantRemoveTable child : plan) {
            if (children.getOrDefault(table.name(), Set.of()).contains(child.name())) {
                order(child, plan, children, visited, visiting, ordered, database);
            }
        }
        visiting.remove(table.name());
        visited.add(table.name());
        ordered.add(table);
    }

    /**
     * 锁住本地任务行并验证租户与组织范围。
     */
    private static Map<String, Object> requiredTask(Connection connection, TenantRemoveRequest request) throws SQLException {
        request.validate();
        Map<String, Object> task = task(connection, request.getTaskId(), true);
        if (task == null) {
            throw new IllegalStateException("租户清理任务尚未完成准备");
        }
        sameScope(task, request);
        if (!"SUCCEEDED".equals(task.get("state"))) {
            decodePlan((String) task.get("plan"));
        }
        return task;
    }

    /**
     * 同任务不能跨租户或改变初始组织范围。
     */
    private static void sameScope(Map<String, Object> task, TenantRemoveRequest request) {
        if (((Number) task.get("tenant_id")).longValue() != request.getTenantId()
                || !"SUCCEEDED".equals(task.get("state")) && !scope(request).equals(task.get("org_ids"))) {
            throw new SecurityException("租户清理任务的租户或组织范围不一致");
        }
    }

    /**
     * 显式读取本地断点，调用者选择是否加行锁。
     */
    private static Map<String, Object> task(Connection connection, String taskId, boolean lock) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT task_id,tenant_id,org_ids,quiesced_at,state,plan,prepare_step,prepare_cursor,delete_step,"
                        + "verify_step,verify_cursor,final_check_started,total_steps,created_at"
                        + " FROM sys_tenant_remove_step WHERE task_id=?" + (lock ? " FOR UPDATE" : ""))) {
            statement.setString(1, taskId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= result.getMetaData().getColumnCount(); i++) {
                    row.put(result.getMetaData().getColumnLabel(i).toLowerCase(), result.getObject(i));
                }
                return row;
            }
        }
    }

    /**
     * 业务批次与断点由调用者事务一并提交。
     */
    private static void update(Connection connection, String id, String state, int prepared, int deleted) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE sys_tenant_remove_step SET state=?,prepare_step=?,delete_step=?,updated_at=CURRENT_TIMESTAMP WHERE task_id=?")) {
            statement.setString(1, state);
            statement.setInt(2, prepared);
            statement.setInt(3, deleted);
            statement.setString(4, id);
            statement.executeUpdate();
        }
    }

    /**
     * 本地比例仅表示表步骤，不能作为全局回收完成依据。
     */
    private static TenantRemoveProgress progress(Map<String, Object> task) {
        TenantRemoveProgress result = new TenantRemoveProgress();
        result.setTaskId((String) task.get("task_id"));
        result.setTenantId(String.valueOf(task.get("tenant_id")));
        result.setStatus((String) task.get("state"));
        result.setStage((String) task.get("state"));
        int total = number(task, "total_steps");
        int steps = number(task, "prepare_step") + number(task, "delete_step");
        result.setPercentage(total == 0 ? 0 : Math.min(95, steps * 90 / (total * 2)));
        if ("SUCCEEDED".equals(task.get("state"))) {
            result.setPercentage(100);
        }
        return result;
    }

    /**
     * 读取数据库中非空的整数断点。
     */
    private static int number(Map<String, Object> task, String key) {
        return ((Number) task.get(key)).intValue();
    }

    /**
     * 表列标识符仅允许元数据中的字母、数字与下划线。
     */
    private static String name(String value) {
        if (value == null || !value.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("数据表或字段名称无效");
        }
        return value;
    }

    /**
     * 统一引用经过校验的 SQL 标识符。
     */
    private static String quote(String value) {
        return "`" + name(value) + "`";
    }

    /**
     * 排序去重后的组织集合用于确认跨重试范围保持一致。
     */
    private static String scope(TenantRemoveRequest request) {
        return request.getOrgIds().stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * 对已编码主键计算不可变索引，仅用于任务定位，不用于推测 SQL 所属租户。
     */
    private static String hashKey(String encoded) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(encoded.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /**
     * Base64 分段保存主键，避免字符串分隔符与业务主键冲突。
     */
    private static String encodeValues(List<String> values) {
        return values.stream().map(value -> value == null ? "~"
                : Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8))).collect(Collectors.joining("."));
    }

    /**
     * 使用真实主键元组生成参数化 IN 条件。
     */
    private static String keysCondition(TenantRemoveTable table, List<TenantRemoveRow> rows) {
        String columns = table.keys().stream().map(TenantRemoveEngine::quote).collect(Collectors.joining(","));
        String tuple = "(" + table.keys().stream().map(key -> "?").collect(Collectors.joining(",")) + ")";
        return "(" + columns + ") IN (" + rows.stream().map(row -> tuple).collect(Collectors.joining(",")) + ")";
    }

    /**
     * 按元数据绑定主键，避免大整数经浮点转换。
     */
    private static void bindKeys(PreparedStatement statement, TenantRemoveTable table, List<TenantRemoveRow> rows) throws SQLException {
        int parameter = 1;
        for (TenantRemoveRow row : rows) {
            for (int index = 0; index < table.keys().size(); index++) {
                String value = row.keys().get(index);
                if (value == null) {
                    throw diagnostic(statement.getConnection(), table.name(), "待清理记录的主键为空");
                }
                if (table.keyTypes().get(index) == Types.DECIMAL) {
                    statement.setBigDecimal(parameter++, new BigDecimal(value));
                } else {
                    statement.setString(parameter++, value);
                }
            }
        }
    }

    /**
     * 还原逐段编码，空字符串与空值保持区分。
     */
    private static List<String> decodeValues(String encoded) {
        if (encoded == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String value : encoded.split("\\.", -1)) {
            result.add("~".equals(value) ? null : new String(Base64.getMimeDecoder().decode(value), StandardCharsets.UTF_8));
        }
        return result;
    }

    /**
     * 序列化固定计划，SQL 谓词单独编码避免分隔符冲突。
     */
    private static String encodePlan(List<TenantRemoveTable> plan) {
        return PLAN_FORMAT + plan.stream().map(table -> table.name() + ";" + Base64.getEncoder().encodeToString(
                table.predicate().getBytes(StandardCharsets.UTF_8)) + ";" + String.join(",", table.keys()) + ";"
                + table.keyTypes().stream().map(String::valueOf).collect(Collectors.joining(",")) + ";"
                + String.join(",", table.payloadColumns())).collect(Collectors.joining("\n"));
    }

    /**
     * 每批及资源读取前重查保留范围，防止旧计划回收新增保留表。
     */
    private List<TenantRemoveTable> checkedPlan(Connection connection, TenantRemoveRequest request, String encoded) throws SQLException {
        List<TenantRemoveTable> plan = decodePlan(encoded);
        Set<String> retainedParents = retainedParents(connection, database(connection), request);
        for (TenantRemoveTable table : plan) {
            if (isPreserved(table.name()) || retainedParents.contains(table.name())) {
                throw diagnostic(connection, table.name(),
                        "原清理计划包含当前保留范围或保留表外键依赖的父表，已停止处理，请先核实已执行范围");
            }
            String rule = rules.getProperty(table.name(), "");
            if (ownerRule(rule) || rule.startsWith("where:") || rule.startsWith("direct:")) {
                String expected = ownerRule(rule) ? ownerPredicate(table.name(), request) : ruleSql(table.name(), request);
                if (!expected.equals(table.predicate())) {
                    throw diagnostic(connection, table.name(),
                            "原清理计划与当前安全归属规则不一致，已停止处理，请先核实已执行范围");
                }
            }
            if ((table.predicate().startsWith(quote(table.name()) + ".tenant_id=")
                    && !table.predicate().equals(tenantPredicate(table.name(), request)))
                    || (table.predicate().startsWith(quote(table.name()) + ".org_id IN (")
                    && !table.predicate().equals(organizationPredicate(table.name(), request)))) {
                throw diagnostic(connection, table.name(),
                        "原清理计划未校验租户或组织 ID 原值，已停止处理，请先核实已执行范围");
            }
        }
        return plan;
    }

    /**
     * 对比实际待删表，结构与归属规则始终和表计划一致。
     */
    private void requireCurrentPlan(Connection connection, TenantRemoveRequest request,
                                    List<TenantRemoveTable> original, String stage) throws SQLException {
        List<TenantRemoveTable> current = plan(connection, request);
        if (!original.equals(current)) {
            throw new TenantRemoveDiagnosticException(stage + "，表结构或租户归属规则发生变化，已停止清理；"
                    + planChanges(database(connection), original, current));
        }
    }

    /**
     * 仅展示变化的实际库表，不暴露归属 SQL 或业务数据；限制数量以适配持久化诊断长度。
     */
    private static String planChanges(String database, List<TenantRemoveTable> original, List<TenantRemoveTable> current) {
        Map<String, TenantRemoveTable> before = original.stream()
                .collect(Collectors.toMap(TenantRemoveTable::name, table -> table));
        Map<String, TenantRemoveTable> after = current.stream()
                .collect(Collectors.toMap(TenantRemoveTable::name, table -> table));
        List<String> changes = new ArrayList<>();
        for (String type : List.of("新增", "移除", "定义变化")) {
            List<String> names = ("移除".equals(type) ? before : after).keySet().stream()
                    .filter(table -> switch (type) {
                        case "新增" -> !before.containsKey(table);
                        case "移除" -> !after.containsKey(table);
                        default -> before.containsKey(table) && !before.get(table).equals(after.get(table));
                    }).sorted().toList();
            if (!names.isEmpty()) {
                changes.add(type + " " + names.size() + " 张表：" + names.stream().limit(10)
                        .map(table -> database + "." + table).collect(Collectors.joining("、"))
                        + (names.size() > 10 ? "等" : ""));
            }
        }
        if (changes.isEmpty()) {
            int index = 0;
            while (index < original.size() && original.get(index).equals(current.get(index))) {
                index++;
            }
            changes.add("执行顺序变化，原数据表：" + database + "." + original.get(index).name()
                    + "，当前数据表：" + database + "." + current.get(index).name());
        }
        return String.join("；", changes);
    }

    /**
     * 读取带协议版本的服务端表计划，拒绝混用旧逐行快照计划。
     */
    private static List<TenantRemoveTable> decodePlan(String encoded) {
        if (!encoded.startsWith(PLAN_FORMAT)) {
            throw new IllegalStateException("旧版快照任务不能使用无快照协议继续，请先用旧版完成原任务");
        }
        encoded = encoded.substring(PLAN_FORMAT.length());
        List<TenantRemoveTable> plan = new ArrayList<>();
        for (String line : encoded.split("\n")) {
            String[] fields = line.split(";", -1);
            plan.add(new TenantRemoveTable(name(fields[0]),
                    new String(Base64.getDecoder().decode(fields[1]), StandardCharsets.UTF_8),
                    fields[2].isEmpty() ? List.of() : List.of(fields[2].split(",")),
                    fields[3].isEmpty() ? List.of() : List.of(fields[3].split(",")).stream().map(Integer::valueOf).toList(),
                    fields[4].isEmpty() ? List.of() : List.of(fields[4].split(","))));
        }
        return plan;
    }
}
