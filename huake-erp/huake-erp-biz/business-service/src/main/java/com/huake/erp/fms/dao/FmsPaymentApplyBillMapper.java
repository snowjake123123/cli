package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizPurchasePaymentListVo;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsPaymentApplyBillReqVo;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillBaseVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillPageVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyRelationVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 付款申请单持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-25
 */
@Mapper
public interface FmsPaymentApplyBillMapper extends BaseMapper<FmsPaymentApplyBillBase> {

    /**
     * 付款申请单列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数实体类
     * @return 付款申请单列表
     */
    @DataScope(tableAlias = "fpabb", tableColumn = "create_by")
    Page<FmsPaymentApplyBillPageVo> listPaymentApplyBill(Page<FmsPaymentApplyBillPageVo> page,
                                                         @Param("reqVo") FmsPaymentApplyBillReqVo reqVo);

    List<FmsPaymentApplyBillBaseVo> getPaymentApplySettlementIds(@Param("settlementIds") List<Long> settlementIds);

    void clearSubmitDate(@Param("orderId") Long formId);

    List<BizRefundApplyInfosForSaleProfitDTO> selectAfterSaleSourceBySaleId(@Param("saleIds") List<Long> saleIds);

    List<BizRefundApplyInfosForSaleProfitDTO> selectSaleReturnSourceBySaleId(@Param("saleIds") List<Long> saleIds);


    List<BizRefundApplyInfosForSaleProfitDTO> selectSaleSourceBySaleId(@Param("saleIds") List<Long> saleIds);

    @DataScope(tableAlias = "fpabb", tableColumn = "create_by")
    List<String> funnelApplicant(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo paramVo);

    int updatePaymentApplyBillTotalAmount(@Param("paymentApplyBillBases") List<FmsPaymentApplyBillBase> paymentApplyBillBases);

    List<FmsPaymentApplyBillBase> getPaymentApplyBillByRelationIds(@Param("relationIds") List<Long> relationIds,
                                                                   @Param("billStatusList") List<Integer> billStatusList);

    List<FmsPaymentApplyRelationVo> getPaymentApplyAndRelationByRelationIds(@Param("relationIds") List<Long> relationIds,
                                                                            @Param("billStatusList") List<Integer> billStatusList);

    int batchSave(@Param("paymentApplyBillBases") List<FmsPaymentApplyBillBase> paymentApplyBillBases);

    List<BizPurchasePaymentListVo> getApplyAndPaymentByPurchaseId(@Param("purchaseIds") List<Long> purchaseIds);

    List<FmsApplyBillRelationOrder> getPaymentAmountByPurchaseId(@Param("purchaseIds") List<Long> purchaseIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsPaymentApplyBillBase> selectAllApplyNoTenant();

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchNoTenant(@Param("applyBillList") List<FmsPaymentApplyBillBase> applyBillList);

    List<FmsApplyBillRelationOrder> selectApplyAmountByPurchaseOrderId(@Param("purchaseOrderId")  Long purchaseOrderId);

    @DataScope(tableAlias = "fpabb", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    @DataScope(tableAlias = "fpabb", tableColumn = "create_by")
    Page<FmsInputRelOrderPageRespVo> selectPaymentApplyForInputInvoice(Page<FmsInputRelOrderPageRespVo> page,
                                                                       @Param("reqVo") FmsInputRelOrderPageVo pageVo);
    @DataScope(tableAlias = "fpabb", tableColumn = "create_by")
    Page<SysUser> selectPaymentApplyCreatorForInputInvoice(Page<SysUser> page,
                                                           @Param("reqVo") FmsInputRelOrderPageVo pageVo);
}
