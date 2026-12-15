package com.huake.erp.ad.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.ad.entity.BizAdApply;
import com.huake.erp.ad.vo.req.AdApplyReqVo;
import com.huake.erp.ad.vo.resp.AdApplyDetailVo;
import com.huake.erp.ad.vo.resp.AdApplyPageVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 广告申请Mapper
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Mapper
public interface BizAdApplyMapper extends BaseMapper<BizAdApply> {

    /**
     * 分页查询广告申请列表
     * <p>组织隔离：仅查询当前登录组织（marketing_ad_apply.org_id）的数据。</p>
     * <p>数据权限：按 @DataScope 注解根据角色配置的数据权限过滤（申请人维度）；
     * 当前用户作为审批人的记录仍通过 OR EXISTS 子查询保留，确保审批人可见自己参与审批的单据。</p>
     */
    @DataScope(tableAlias = "baa", tableColumn = "applicant_id")
    Page<AdApplyPageVo> listAdApply(Page<AdApplyPageVo> page,
                                    @Param("reqVo") AdApplyReqVo reqVo,
                                    @Param("currentUserId") Long currentUserId,
                                    @Param("orgId") Long orgId);

    /**
     * 查询广告申请详情
     * <p>orgId 参与过滤：其它组织的单号查不到，由调用方按单据不存在处理。</p>
     */
    AdApplyDetailVo getAdApplyDetail(@Param("applyId") Long applyId, @Param("orgId") Long orgId);

    /**
     * 统计广告申请已关联的（未删除）付款申请单数量
     * <p>用于生成付款申请单时的重复校验：实时判断关联关系是否存在，
     * 不再依赖主表存储列 payment_no，避免单据删除/撤回后残留脏数据导致误拦截。</p>
     *
     * @param applyId 广告申请ID
     * @return 关联的未删除付款申请单数量
     */
    Integer countPaymentApplyRelation(@Param("applyId") Long applyId);

    /**
     * 动态漏斗：查询去重的字段值（申请人/部门/服务商）
     * <p>组织隔离：与广告申请列表同口径，仅统计当前登录组织的数据。</p>
     * <p>数据权限：按 @DataScope 注解根据角色配置的数据权限过滤（申请人维度）；
     * 当前用户作为审批人的记录仍通过 OR EXISTS 子查询保留。</p>
     */
    @DataScope(tableAlias = "baa", tableColumn = "applicant_id")
    List<AdFunnelOptionVo> listFunnelOptions(@Param("reqVo") AdApplyReqVo reqVo,
                                             @Param("currentUserId") Long currentUserId,
                                             @Param("orgId") Long orgId);

    /**
     * 渠道卡片数据源：查询所有已审批通过/执行中的广告申请（含数据权限过滤）
     * <p>用于 {@link com.huake.erp.ad.service.BizAdApplyService#listChannelCards()} 渠道卡片聚合。
     * 组织隔离：仅查询当前登录组织（marketing_ad_apply.org_id）的申请。</p>
     * <p>数据权限：按 @DataScope 注解根据角色配置的数据权限过滤（申请人维度）；
     * 当前用户作为审批人的记录仍通过 OR EXISTS 子查询保留。</p>
     */
    @DataScope(tableAlias = "baa", tableColumn = "applicant_id")
    List<BizAdApply> listAppliesForCards(@Param("reqVo") AdApplyReqVo reqVo,
                                         @Param("currentUserId") Long currentUserId,
                                         @Param("orgId") Long orgId);
}
