package com.huake.erp.tenantremove;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.tenantremove.core.TenantRemoveEngine;
import com.huake.erp.tenantremove.core.TenantRemoveProgress;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import com.huake.erp.tenantremove.core.TenantRemoveResourcePage;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.domain.EntityScanner;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * erp 本地清理执行器：完成禁用登录及撤销会话后按批次清理，删除与断点共用声明式事务。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Service
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveWorker {

    /**
     * 仅匹配独立的备份命名片段，避免把包含相似字母的正式业务表误判为备份表。
     */
    private static final Pattern BACKUP_TABLE = Pattern.compile("(^|_)(bak|backup)(_|$)", Pattern.CASE_INSENSITIVE);

    /**
     * 本服务数据库，不能由调用方指定数据源或库名。
     */
    private final DataSource dataSource;

    /**
     * 跨服务共用的元数据检查、表级断点及分批物理清理实现。
     */
    private final TenantRemoveEngine engine;

    /**
     * 开启功能时先检查迁移列，避免运行到一半才发现脚本未发布。
     */
    public TenantRemoveWorker(DataSource dataSource, SqlSessionFactory sqlSessionFactory,
                              ApplicationContext applicationContext) throws IOException, SQLException, ClassNotFoundException {
        this.dataSource = dataSource;
        this.engine = new TenantRemoveEngine("erp", getClass().getClassLoader(),
                ignoredTables(sqlSessionFactory, applicationContext));
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT org_ids,quiesced_at,prepare_step,delete_step,verify_step,final_check_started"
                             + " FROM sys_tenant_remove_step LIMIT 0")) {
            statement.executeQuery().close();
            requireProcessPrivilege(connection);
        }
    }

    /**
     * ERP 纳入实体表、业务枚举定义的动态记录表及显式审阅的 tenant 表，备份仍保留。
     */
    private static Predicate<String> ignoredTables(SqlSessionFactory sqlSessionFactory, ApplicationContext applicationContext)
            throws ClassNotFoundException, IOException {
        Set<String> tables = new HashSet<>();
        // 先等待 SqlSessionFactory 初始化，覆盖未显式标注 @TableName 的 MyBatis-Plus 实体。
        for (TableInfo table : TableInfoHelper.getTableInfos()) {
            if (table.getConfiguration() == sqlSessionFactory.getConfiguration()) {
                tables.add(table.getTableName().toLowerCase(Locale.ROOT));
            }
        }
        // XML Mapper 使用的实体可能没有注册到 TableInfo 缓存，继续扫描应用实体注解。
        for (Class<?> entity : new EntityScanner(applicationContext).scan(TableName.class)) {
            TableInfo table = TableInfoHelper.getTableInfo(entity);
            String name = table == null ? entity.getAnnotation(TableName.class).value() : table.getTableName();
            if (name.isBlank()) {
                throw new IllegalStateException("租户清理实体缺少可确定的表映射：" + entity.getName());
            }
            tables.add(name.toLowerCase(Locale.ROOT));
        }
        // 核心实体缺失代表扫描配置异常，不能把空集合当成“全库均可忽略”。
        if (!tables.containsAll(Set.of("sys_user", "sys_organization", "xxl_job_info"))) {
            throw new IllegalStateException("租户清理实体扫描不完整，已停止启动以防误判清理范围");
        }
        // 动态表共用 edit_record/contact_record 实体，复用业务前缀，不能按无实体表漏掉。
        for (TablePreFixEnum prefix : TablePreFixEnum.values()) {
            tables.add(prefix.getTablePreFix() + "edit_record");
            tables.add(prefix.getTablePreFix() + "contact_record");
        }
        // 仅 XML 操作的正式表须逐表审阅并标记 tenant，不放开其他无实体历史表。
        Properties rules = new Properties();
        try (InputStream input = Objects.requireNonNull(TenantRemoveWorker.class.getClassLoader()
                .getResourceAsStream("tenant-remove-rules.properties"), "缺少租户清理归属规则文件");
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            rules.load(reader);
        }
        for (String table : rules.stringPropertyNames()) {
            if ("tenant".equals(rules.getProperty(table))) {
                tables.add(table.toLowerCase(Locale.ROOT));
            }
        }
        Set<String> mappedTables = Set.copyOf(tables);
        return table -> BACKUP_TABLE.matcher(table).find() || !mappedTables.contains(table.toLowerCase(Locale.ROOT));
    }

    /**
     * 独立 Bean 保证事务代理生效；RPC 重试始终推进同一个任务，按剩余归属数据继续删除。
     */
    @Transactional(rollbackFor = Exception.class)
    public TenantRemoveProgress execute(String action, TenantRemoveRequest request) throws SQLException {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try {
            if ("prepare".equals(action)) {
                return engine.prepare(connection, request);
            }
            // 屏障来自 ERP 实际完成的登录撤销，仅等待屏障之前的数据库事务，不保证后台停写。
            engine.confirmLoginBlocked(connection, request);
            return switch (action) {
                case "ready" -> {
                    if (!drained(connection, request)) {
                        TenantRemoveProgress progress = engine.prepare(connection, request);
                        progress.setStage("DRAINING");
                        yield progress;
                    }
                    verifyOrganizations(connection, request);
                    yield engine.confirmPlanReady(connection, request);
                }
                case "delete" -> engine.deleteBatch(connection, request);
                case "verify" -> engine.verify(connection, request);
                case "finish" -> {
                    engine.finish(connection, request);
                    yield engine.prepare(connection, request);
                }
                default -> throw new IllegalArgumentException("不支持的租户清理操作");
            };
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    /**
     * 仅供本地协调器在原任务失败后补入新表；事务锁定全局失败状态，禁止直接 RPC 更新计划。
     */
    @Transactional(rollbackFor = Exception.class)
    public TenantRemoveProgress refreshBeforeDelete(TenantRemoveRequest request, long revision) throws SQLException {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM sys_tenant_remove_job WHERE task_id=? AND tenant_id=? AND state='FAILED'"
                            + " AND phase=2 AND service_index=4 AND revision=? FOR UPDATE")) {
                statement.setString(1, request.getTaskId());
                statement.setLong(2, request.getTenantId());
                statement.setLong(3, revision);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new IllegalStateException("原任务已不处于 ERP 删除失败阶段，不能更新清理计划");
                    }
                }
            }
            return engine.refreshBeforeDelete(connection, request);
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    /**
     * 游标读取资源定位信息，不改变清理断点，也不返回业务正文。
     */
    @Transactional(rollbackFor = Exception.class)
    public TenantRemoveResourcePage resources(TenantRemoveRequest request) throws SQLException {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try {
            return engine.resources(connection, request);
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    /**
     * 等待登录撤销前已开始的数据库事务排空；需要 PROCESS 权限，不涵盖未来后台写入。
     */
    private boolean drained(Connection connection, TenantRemoveRequest request) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.innodb_trx"
                        + " WHERE trx_mysql_thread_id<>CONNECTION_ID() AND trx_started<=?")) {
            statement.setTimestamp(1, Timestamp.from(Instant.parse(request.getLoginBlockedAt())));
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1) == 0;
            }
        }
    }

    /**
     * 无 PROCESS 时 innodb_trx 可能只显示自身事务，必须拒绝误判为全部排空。
     */
    private void requireProcessPrivilege(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SHOW GRANTS FOR CURRENT_USER");
             ResultSet grants = statement.executeQuery()) {
            while (grants.next()) {
                String grant = grants.getString(1).toUpperCase(Locale.ROOT);
                if (grant.contains(" ON *.* TO ") && (grant.startsWith("GRANT ALL PRIVILEGES ")
                        || grant.substring(0, grant.indexOf(" ON ")).contains("PROCESS"))) {
                    return;
                }
            }
        }
        throw new IllegalStateException("租户清理需要数据库账号显式拥有全局 PROCESS 权限");
    }

    /**
     * 旧建组织事务可能在禁用后提交，排空后再次检查，保证删除屏障前发现范围变化。
     */
    private void verifyOrganizations(Connection connection, TenantRemoveRequest request) throws SQLException {
        Set<Long> expected = new HashSet<>(request.getOrgIds());
        try (PreparedStatement statement = connection.prepareStatement("SELECT org_id FROM sys_organization WHERE tenant_id=?")) {
            statement.setLong(1, request.getTenantId());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    if (!expected.remove(result.getLong(1))) {
                        throw new IllegalStateException("等待后台事务排空期间组织范围发生变化，已停止清理");
                    }
                }
            }
        }
        if (!expected.isEmpty()) {
            throw new IllegalStateException("等待后台事务排空期间组织范围发生变化，已停止清理");
        }
    }
}
