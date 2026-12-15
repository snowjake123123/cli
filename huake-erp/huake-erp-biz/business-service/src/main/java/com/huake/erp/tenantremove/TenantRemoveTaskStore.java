package com.huake.erp.tenantremove;

import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 独立事务代理固化登录撤销结果并提交最终清理状态。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Service
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveTaskStore {

    /**
     * 与协调器共用 ERP 数据源。
     */
    private final JdbcTemplate jdbc;

    /**
     * 共用控制库连接，事务边界由 Spring 代理管理。
     */
    public TenantRemoveTaskStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 实际撤销登录缓存后固化屏障；沿用旧列名 quiesced_at，仅表示登录已禁用且会话已撤销。
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmLoginBlocked(TenantRemoveRequest request, long revision) {
        Integer disabled = jdbc.queryForObject("SELECT is_enabled FROM sys_tenant WHERE tenant_id=? FOR UPDATE",
                Integer.class, request.getTenantId());
        if (disabled == null || disabled != 1) {
            throw new IllegalStateException("租户尚未禁用，不能开始清理");
        }
        int updated = jdbc.update("UPDATE sys_tenant_remove_job SET state='RUNNING',quiesced_at=COALESCE(quiesced_at,CURRENT_TIMESTAMP(6)),"
                        + "message=NULL,revision=revision+1,updated_at=CURRENT_TIMESTAMP(6)"
                        + " WHERE task_id=? AND tenant_id=? AND phase=1"
                        + " AND state IN('WAITING_LOGIN','WAITING_QUIESCENCE') AND revision=?",
                request.getTaskId(), request.getTenantId(), revision);
        if (updated != 1) {
            throw new IllegalStateException("确认登录撤销时任务阶段或版本已变化，请重新查询任务状态");
        }
    }

    /**
     * 全部服务复核后，在同一事务中清空主记录旧引用并完成任务。
     * 兼容已完成复核并进入旧存储等待阶段的任务。
     */
    @Transactional(rollbackFor = Exception.class)
    public void complete(TenantRemoveRequest request, long revision) {
        jdbc.queryForObject("SELECT tenant_id FROM sys_tenant WHERE tenant_id=? FOR UPDATE", Long.class, request.getTenantId());
        int updated = jdbc.update("UPDATE sys_tenant_remove_job SET state='SUCCEEDED',phase=7,service_index=0,percentage=100,"
                        + "org_ids='',resource_cursor=NULL,message=NULL,revision=revision+1,updated_at=CURRENT_TIMESTAMP(6)"
                        + ",cleanup_ready_at=COALESCE(cleanup_ready_at,CURRENT_TIMESTAMP(6))"
                        + " WHERE task_id=? AND tenant_id=? AND revision=? AND execution_mode='STREAM'"
                        + " AND ((state='RUNNING' AND phase=5 AND service_index=4)"
                        + " OR (state IN('RUNNING','WAITING_STORAGE') AND phase=6 AND service_index=0))",
                request.getTaskId(), request.getTenantId(), revision);
        if (updated == 1) {
            // 旧 Manager 证照关联使用平台租户 -1，真实归属由证照类型及目标租户 obj_id 确定。
            jdbc.update("DELETE FROM sys_file_related WHERE tenant_id=-1 AND obj_id=? AND obj_type IN (?,?)",
                    request.getTenantId(), FileObjTypeEnum.TENANT_BUSINESS_LICENSE.getObjType(),
                    FileObjTypeEnum.TENANT_POWER_OFATTORNEY.getObjType());
            jdbc.update("UPDATE sys_tenant SET delete_flag=1,is_enabled=1,business_license=NULL,power_of_attorney=NULL,"
                            + "authorization_code=NULL,authorization_code_failure_time=NULL WHERE tenant_id=?",
                    request.getTenantId());
        }
    }
}
