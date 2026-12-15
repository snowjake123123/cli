package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.dto.WecomOrgBindOverviewCountDto;
import com.huake.erp.wecom.entity.WecomOrgBind;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Date;

/**
 * 企微组织与企微组织绑定数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomOrgBindMapper extends JhBaseMapper<WecomOrgBind> {

    @Select({
            "SELECT org_bind_id, org_id, corp_app_id, corp_id, bind_status, bind_time,",
            "activate_time, unbind_time, unbind_reason, last_full_sync_time, sync_status,",
            "delete_flag, tenant_id, create_by, create_time, update_by, update_time",
            "FROM wecom_org_bind",
            "WHERE org_id = #{orgId} AND bind_status = 1 AND delete_flag = 0 LIMIT 1"
    })
    WecomOrgBind selectActiveByOrgId(@Param("orgId") Long orgId);

    /**
     * 异步联系人事件按组织和租户查询已激活企微绑定。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select({
            "SELECT org_bind_id, org_id, corp_app_id, corp_id, bind_status, bind_time,",
            "activate_time, unbind_time, unbind_reason, last_full_sync_time, sync_status,",
            "delete_flag, tenant_id, create_by, create_time, update_by, update_time",
            "FROM wecom_org_bind",
            "WHERE org_id = #{orgId} AND tenant_id = #{tenantId}",
            "AND bind_status = 1 AND delete_flag = 0 LIMIT 1"
    })
    WecomOrgBind selectActiveByOrgIdAndTenant(@Param("orgId") Long orgId,
                                              @Param("tenantId") Long tenantId);

    /**
     * 按企微组织CorpID查询唯一有效ERP组织绑定。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select({
            "SELECT org_bind_id, org_id, corp_app_id, corp_id, bind_status, bind_time,",
            "activate_time, unbind_time, unbind_reason, last_full_sync_time, sync_status,",
            "delete_flag, tenant_id, create_by, create_time, update_by, update_time",
            "FROM wecom_org_bind",
            "WHERE corp_id = #{corpId} AND bind_status = 1 AND delete_flag = 0 LIMIT 1"
    })
    WecomOrgBind selectActiveByCorpId(@Param("corpId") String corpId);

    /**
     * 统计指定ERP组织在当前租户下仍然有效的企微绑定数量。
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer countValidByOrgId(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 查询指定ERP组织在当前租户下唯一有效的企微绑定。
     *
     * <p>调用方必须先通过{@link #countValidByOrgId(Long, Long)}校验数量不大于一。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomOrgBind selectOneValidByOrgId(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 统计指定应用在当前租户下仍然有效的组织绑定数量。
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer countValidByCorpAppId(@Param("corpAppId") Long corpAppId,
                                  @Param("tenantId") Long tenantId);

    /**
     * 查询指定应用在当前租户下唯一有效的组织绑定。
     *
     * <p>调用方必须先通过{@link #countValidByCorpAppId(Long, Long)}校验数量不大于一。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomOrgBind selectOneValidByCorpAppId(@Param("corpAppId") Long corpAppId,
                                           @Param("tenantId") Long tenantId);

    /**
     * 公开回调或异步同步场景按主键和租户查询组织绑定。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomOrgBind selectByIdAndTenant(@Param("orgBindId") Long orgBindId,
                                     @Param("tenantId") Long tenantId);

    /**
     * 查询组织绑定卡片所需的员工和外部联系人统计。
     *
     * <p>统计 SQL 显式携带租户和绑定条件，供管理端概览接口使用。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomOrgBindOverviewCountDto selectOverviewCount(@Param("orgBindId") Long orgBindId,
                                                     @Param("tenantId") Long tenantId);

    /**
     * 回调验证成功后，将待激活绑定原子更新为已绑定。
     */
    @InterceptorIgnore(tenantLine = "true")
    int activatePendingBind(@Param("orgBindId") Long orgBindId,
                            @Param("corpAppId") Long corpAppId,
                            @Param("tenantId") Long tenantId,
                            @Param("pendingStatus") Integer pendingStatus,
                            @Param("activeStatus") Integer activeStatus,
                            @Param("activateTime") Date activateTime,
                            @Param("updateBy") Long updateBy);

    /**
     * 异步同步任务更新组织的同步状态。
     *
     * @param lastFullSyncTime 仅同步成功时传入；为空时不覆盖历史成功时间
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateSyncStatus(@Param("orgBindId") Long orgBindId,
                         @Param("tenantId") Long tenantId,
                         @Param("syncStatus") Integer syncStatus,
                         @Param("lastFullSyncTime") Date lastFullSyncTime,
                         @Param("updateBy") Long updateBy,
                         @Param("updateTime") Date updateTime);

    /**
     * 应用切换可信域名后，将仍有效的组织绑定重置为等待新回调地址验证。
     */
    int resetForTrustedDomainChange(@Param("corpAppId") Long corpAppId,
                                    @Param("tenantId") Long tenantId,
                                    @Param("pendingStatus") Integer pendingStatus,
                                    @Param("updateBy") Long updateBy,
                                    @Param("updateTime") Date updateTime);
}
