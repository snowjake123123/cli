package com.huake.erp.mail.tenantremove;

import com.huake.erp.mail.event.MailListenerWatchManager;
import com.huake.erp.mail.folder.MailFolderHelper;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.tenantremove.core.TenantRemoveEngine;
import com.huake.erp.tenantremove.core.TenantRemoveProgress;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import com.huake.erp.tenantremove.core.TenantRemoveResource;
import com.huake.erp.tenantremove.core.TenantRemoveResourcePage;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
 * mail 本地清理执行器：完成禁用登录及撤销会话后按批次清理，删除与断点共用声明式事务。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Service
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveWorker {

    /**
     * 本服务数据库，不能由调用方指定数据源或库名。
     */
    private final DataSource dataSource;

    /**
     * 跨服务共用的元数据检查、表级断点及分批物理清理实现。
     */
    private final TenantRemoveEngine engine;
    /**
     * 邮件服务的租户缓存、账号监听与连接池。
     */
    private final RedissonClient redisson;
    private final MailListenerWatchManager listeners;
    private final MailConnectionPoolManager connections;

    /**
     * 开启功能时先检查迁移列，避免运行到一半才发现脚本未发布。
     */
    public TenantRemoveWorker(DataSource dataSource, RedissonClient redisson, MailListenerWatchManager listeners,
                              MailConnectionPoolManager connections) throws IOException, SQLException {
        this.dataSource = dataSource;
        this.redisson = redisson;
        this.listeners = listeners;
        this.connections = connections;
        this.engine = new TenantRemoveEngine("mail", getClass().getClassLoader());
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
     * 清理租户缓存和邮箱账号会话，仅向 ERP 返回本页需删除的独立邮件对象。
     */
    public TenantRemoveResourcePage cleanup(TenantRemoveRequest request, TenantRemoveResourcePage page) {
        if (request.getCursor() == null) {
            redisson.getKeys().deleteByPattern(request.getTenantId() + ":*");
            redisson.getKeys().deleteByPattern("mail:init:account:" + request.getTenantId() + ":*");
        }
        List<TenantRemoveResource> objects = new ArrayList<>();
        for (TenantRemoveResource resource : page.resources()) {
            switch (resource.table()) {
                case "mail_account" -> {
                    Long accountId = Long.valueOf(resource.keys().get(0));
                    MailFolderHelper.removeAccount(accountId);
                    listeners.removeListener(accountId);
                    connections.clearPool(accountId);
                    redisson.getKeys().deleteByPattern("mail_sync:" + accountId + ":*");
                }
                case "mail_content", "mail_sync_process" -> objects.add(resource);
                case "mail_info" -> redisson.getKeys().delete(MailCachePrefix.buildMailSendKey(Long.valueOf(resource.keys().get(0))));
                case "mail_read_status" -> redisson.getKeys().delete(
                        MailCachePrefix.buildMailReadTraceKey(Long.valueOf(resource.keys().get(0))));
                default -> {
                }
            }
        }
        return new TenantRemoveResourcePage(objects, page.nextCursor(), page.hasMore());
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
