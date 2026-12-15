package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanReqVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPdList;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Mapper
public interface BizSupplyPlanMapper extends BaseMapper<BizSupplyPlanBase> {

    /**
     * 分页查询
     *
     * @param page 分页模型
     * @param reqVo 查询参数
     * @return 供货计划单列表
     */
    @AccessControl
    Page<BizSupplyPlanPageVo> findList(Page<BizSupplyPlanPageVo> page, @Param("reqVo") BizSupplyPlanReqVo reqVo);

    @AccessControl
    List<BizSupplyPlanPageVo> findList(@Param("reqVo") BizSupplyPlanReqVo reqVo);

    @AccessControl
    List<DownListVo> petitionerFunnel(@Param("reqVo") BizSupplyPlanReqVo reqVo);

    List<BizSupplyPdList> selectSupplyPdStockUpBySaleIds(@Param("saleIds") List<Long> saleIds);

    List<BizSupplyPdList> selectSalePdStockUpBySaleIds(@Param("saleIds") List<Long> saleIds);

    @AccessControl
    List<DownListVo> funnelCreator(@Param("reqVo") BizSupplyPlanReqVo reqVo);

    @AccessControl
    List<DownListVo> funnelCooperation(@Param("reqVo") BizSupplyPlanReqVo reqVo);

    Page<SysUser> follower(@Param("reqVo") BizSupplyPlanReqVo reqVo, Page<SysUser> tPage);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyPlanBase> listBySupplyIds(@Param("supplyIds") Set<Long> supplyIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyPlanBase> listBySourceIds(@Param("sourceIds") Set<Long> sourceIds);

    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    /**
     * 通过销售订单ID查询关联的销售询价单
     * 支持两条路径：
     * 1. 销售订单 → 销售询价单 → 采购询价单
     * 2. 销售订单 → 销售报价单 → 销售询价单 → 采购询价单
     *
     * @param saleId 销售订单ID
     * @param saleType 销售订单类型，12 内销、13 出口
     * @param orgId 供货计划所属组织，询价及源单必须属于该组织
     * @return 销售询价单
     */
    InqSaleInquiry querySaleInquiryIdBySaleId(@Param("saleId") Long saleId,
                                              @Param("saleType") Integer saleType,
                                              @Param("orgId") Long orgId);
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getCompletedSupplyPlanPdIds(@Param("supplyPlanIds") List<Long> supplyPlanIds);

    /**
     * 物理删除供货计划单
     *
     * @param supplyPlanIds 供货计划单id集合
     */
    void physicalDelete(@Param("supplyPlanIds") List<Long> supplyPlanIds);
}
