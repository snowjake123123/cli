package com.huake.erp.ad.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.ad.entity.BizAdLedger;
import com.huake.erp.ad.vo.req.AdLedgerReqVo;
import com.huake.erp.ad.vo.resp.AdBrandCardVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.ad.vo.resp.AdLedgerPageVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 广告台账Mapper
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Mapper
public interface BizAdLedgerMapper extends BaseMapper<BizAdLedger> {

    /**
     * 分页查询广告台账执行列表（PRD 4.2.2）
     * <p>组织隔离：仅查询当前登录组织（marketing_ad_apply.org_id）的数据。</p>
     * <p>数据权限：与广告申请 listAdApply 一致，按角色配置的数据权限过滤（申请人维度）；
     * 当前用户作为审批人的记录仍通过 OR EXISTS 子查询保留。</p>
     */
    @DataScope(tableAlias = "aa", tableColumn = "applicant_id")
    Page<AdLedgerPageVo> listAdLedger(Page<AdLedgerPageVo> page,
                                      @Param("reqVo") AdLedgerReqVo reqVo,
                                      @Param("currentUserId") Long currentUserId,
                                      @Param("orgId") Long orgId);

    /**
     * 查询品牌卡片数据（PRD 4.2.3：品牌名称、资源数量、合同金额）
     * <p>组织隔离：与 listAdLedger 一致，仅统计当前登录组织的数据。</p>
     * <p>数据权限：与 listAdLedger 一致，按角色配置的数据权限过滤（申请人维度）。</p>
     */
    @DataScope(tableAlias = "aa", tableColumn = "applicant_id")
    List<AdBrandCardVo> listBrandCards(@Param("reqVo") AdLedgerReqVo reqVo,
                                       @Param("currentUserId") Long currentUserId,
                                       @Param("orgId") Long orgId);

    /**
     * 动态漏斗：查询去重的字段值（品牌/渠道/申请人），仅统计台账可见的已审批/执行中/已完成申请
     * <p>组织隔离：与列表同口径，仅统计当前登录组织的数据。</p>
     * <p>数据权限：按 @DataScope 注解根据角色配置的数据权限过滤（申请人维度）；
     * 当前用户作为审批人的记录仍通过 OR EXISTS 子查询保留。</p>
     */
    @DataScope(tableAlias = "aa", tableColumn = "applicant_id")
    List<AdFunnelOptionVo> listFunnelOptions(@Param("reqVo") AdLedgerReqVo reqVo,
                                             @Param("currentUserId") Long currentUserId,
                                             @Param("orgId") Long orgId);
}
