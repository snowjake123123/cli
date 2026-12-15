package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignPageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignPageResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailFunnelUserResp;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * UMail营销活动 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCampaignMapper extends JhBaseMapper<EdmUmailCampaign> {

    /**
     * 分页查询活动列表
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return 活动分页结果
     */
    @DataScope(tableAlias = "euc", tableColumn = "create_by")
    Page<EdmUmailCampaignPageResp> getPage(Page<EdmUmailCampaignPageResp> page, @Param("req") EdmUmailCampaignPageReq req);

    /**
     * 创建人动态漏斗
     *
     * @param page 分页参数
     * @param req  查询条件
     * @return 创建人分页结果
     */
    @DataScope(tableAlias = "euc", tableColumn = "create_by")
    Page<EdmUmailFunnelUserResp> funnelCreateBy(Page<EdmUmailFunnelUserResp> page, @Param("req") EdmUmailCampaignPageReq req);

    /**
     * 详情权限校验
     *
     * @param id    活动ID
     * @param orgId 组织ID
     * @param reqVo 权限参数
     * @return 命中数量
     */
    @DataScope(tableAlias = "euc", tableColumn = "create_by")
    int detailPermissionCheck(@Param("id") Long id, @Param("orgId") Long orgId, @Param("reqVo") PermissionParamVo reqVo);

    /**
     * 物理删除活动（绕过 @TableLogic 逻辑删除）
     *
     * @param ids 活动ID列表
     */
    void physicalDeleteByIds(@Param("ids") List<Long> ids);

    /**
     * 查询列表（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param wrapper 查询条件
     * @return 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCampaign> selectListWithoutTenant(@Param("ew") Wrapper<EdmUmailCampaign> wrapper);

    /**
     * 查询待公平调度的发送中活动（忽略租户）
     *
     * @return 活动列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCampaign> selectDispatchCandidatesWithoutTenant();

    /**
     * 查询待推进或待收口的智能优选发送中活动（忽略租户）
     *
     * @return 活动列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCampaign> selectSmartOptimizeCandidatesWithoutTenant();

    /**
     * 更新活动状态为已完成（忽略租户）
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateFinishWithoutTenant(@Param("campaignId") Long campaignId);

    /**
     * 更新活动清理时间（忽略租户）
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateClearDate(@Param("clearDate") Date clearDate, @Param("campaignIds") List<Long> campaignIds);

    @DataScope(tableAlias = "euc", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("req") EdmUmailCampaignPageReq req);
}
