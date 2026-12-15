package com.huake.erp.risk.tenantremove;

import com.huake.erp.tenantremove.core.TenantRemoveEngine;
import com.huake.erp.tenantremove.core.TenantRemoveProgress;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import com.huake.erp.tenantremove.core.TenantRemoveResourcePage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * risk 本地清理执行器：完成禁用登录及撤销会话后按批次清理，删除与断点共用声明式事务。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Service
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveWorker {

    /**
     * 限制单次 Redis 删除的键数。
     */
    private static final int REDIS_DELETE_BATCH_SIZE = 500;

    /**
     * 本服务数据库，不能由调用方指定数据源或库名。
     */
    private final DataSource dataSource;

    /**
     * 跨服务共用的元数据检查、表级断点及分批物理清理实现。
     */
    private final TenantRemoveEngine engine;

    /**
     * 复用风控服务配置的 Redis 连接和库号。
     */
    private final StringRedisTemplate redisTemplate;

    /**
     * 开启功能时先检查迁移列，避免运行到一半才发现脚本未发布。
     */
    public TenantRemoveWorker(DataSource dataSource, StringRedisTemplate redisTemplate) throws IOException, SQLException {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
        this.engine = new TenantRemoveEngine("risk", getClass().getClassLoader());
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT org_ids,quiesced_at,prepare_step,delete_step,verify_step,final_check_started"
                             + " FROM sys_tenant_remove_step LIMIT 0")) {
            statement.executeQuery().close();
            requireProcessPrivilege(connection);
        }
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
     * 只在资源清理首批扫描目标租户的缓存键，Redis 异常交由调度方处理。
     *
     * @see <a href="https://docs.spring.io/spring-data/redis/docs/2.7.8/api/org/springframework/data/redis/core/RedisTemplate.html#scan-org.springframework.data.redis.core.ScanOptions-">Spring Data Redis 游标扫描</a>
     */
    public void cleanup(TenantRemoveRequest request) {
        if (request.getCursor() != null) {
            return;
        }
        ScanOptions options = ScanOptions.scanOptions()
                .match(request.getTenantId() + ":*")
                .count(REDIS_DELETE_BATCH_SIZE)
                .build();
        List<String> batch = new ArrayList<>(REDIS_DELETE_BATCH_SIZE);
        try (Cursor<String> keys = redisTemplate.scan(options)) {
            while (keys.hasNext()) {
                batch.add(keys.next());
                if (batch.size() == REDIS_DELETE_BATCH_SIZE) {
                    redisTemplate.delete(batch);
                    batch.clear();
                }
            }
        }
        if (!batch.isEmpty()) {
            redisTemplate.delete(batch);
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
}
