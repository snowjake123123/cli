package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.vo.req.BizSupplyReturnListReq;
import com.huake.erp.business.vo.resp.BizSupplyReturnListResp;
import com.huake.erp.business.vo.resp.trace.BizPurchaseReturnTraceVo;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购/生产-退货单(BizSupplyReturn)表数据库访问层
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Mapper
public interface BizSupplyReturnMapper extends BaseMapper<BizSupplyReturn> {

    /**
     * 查询已完成的采购/生产-退货单
     *
     * @return 查询结果
     */
    List<SourceBillVo> getCompletedSupplyReturns(@Param("orgId") Long orgId,
                                                @Param("sourceBillType") Integer sourceBillType);

    /**
     * 列表-分页查询
     *
     * @param req  查询条件
     * @param page 分页参数
     * @return 退货单
     */
    @DataScope(tableAlias = "o", tableColumn = "create_by")
    Page<BizSupplyReturnListResp> pageAll(@Param("req") BizSupplyReturnListReq req,
                                         Page<BizSupplyReturnListResp> page);

    /**
     * 查询不可删除的单据
     *
     * @param idList 主键集合
     * @return 单据编号
     */
    List<String> getCannotBeDelete(@Param("idList") List<Long> idList);

    /**
     * 选单
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 选单列表
     */
    @DataScope(tableAlias = "bro", tableColumn = "create_by")
    Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                  @Param("reqVo") FmsApplyBillSelectBillReqVO reqVo);


    /**
     * 查询采购订单退货轨迹
     *
     * @param purchaseIds 采购订单id
     * @return #{@link BizPurchaseReturnTraceVo}
     */
    List<BizPurchaseReturnTraceVo> getSupplyReturnsByPurchaseId(@Param("purchaseIds") List<Long> purchaseIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyReturn> getSupplyReturnsByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyReturn> getAllTenantByBillIds(@Param("billIds") List<Long> billIds, @Param("billType") Integer billType);

    /**
     * 校验采购或生产退货单全景详情权限。
     *
     * @param permissionVo 单据及用户权限范围
     * @return 是否具有详情查看权限
     */
    @DataScope(tableAlias = "o", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}
