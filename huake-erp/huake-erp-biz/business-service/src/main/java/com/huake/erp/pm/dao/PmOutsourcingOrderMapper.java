package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderPageReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderPageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外订单-基础信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Mapper
public interface PmOutsourcingOrderMapper extends BaseMapper<PmOutsourcingOrder> {

    /**
     * 委外订单-基础信息分页数据获取
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 分页数据
     */
    @AccessControl
    Page<PmOutsourcingOrderPageRespVo> page(@Param("page") Page<PmOutsourcingOrderPageRespVo> page,
                                            @Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-制单人漏斗筛选
     *
     * @param reqVo 查询参数
     * @return 筛选结果
     */
    @AccessControl
    List<SysUser> funnelPrepared(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-协作人漏斗筛选
     *
     * @param reqVo 筛选参数
     * @return 筛选结果
     */
    @AccessControl
    List<SysUser> funnelCoordinator(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-委外部门漏斗筛选
     *
     * @param reqVo 筛选参数
     * @return 筛选结果
     */
    @AccessControl
    List<SysDept> funnelOutsourcingDepartment(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-委外单位漏斗筛选
     *
     * @param reqVo 筛选参数
     * @return 筛选结果
     */
    @AccessControl
    List<BpSupplierArchivesBase> funnelOutsourcingSupplier(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-源单类型
     *
     * @param reqVo 筛选参数
     * @return 筛选结果
     */
    @AccessControl
    List<DownListVo> funnelSourceType(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-源制单人漏斗筛选
     *
     * @param reqVo 筛选参数
     * @return 筛选结果
     */
    @AccessControl
    List<SysUser> funnelSourcePrepared(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 委外订单-基础信息-创建人漏斗筛选
     *
     * @param reqVo 筛选参数
     * @return 筛选结果
     */
    @AccessControl
    List<SysUser> funnelCreator(@Param("reqVo") PmOutsourcingOrderPageReqVo reqVo);

    /**
     * 删除委外订单(物理删除)
     *
     * @param orderIdList 委外订单id列表
     */
    void deleteByOrderIds(@Param("orderIdList") List<Long> orderIdList);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    /**
     * 委外订单选单--合同使用
     *
     * @param page  分页参数
     * @param reqVO 查询参数
     * @return 分页数据
     */
    @AccessControl
    Page<FmsApplyBillSelectBillPageVO> choiceBill(@Param("page") Page<FmsApplyBillSelectBillPageVO> page, @Param("reqVo") FmsApplyBillSelectBillReqVO reqVO);
}
