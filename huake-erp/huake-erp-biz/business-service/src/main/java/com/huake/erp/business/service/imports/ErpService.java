package com.huake.erp.business.service.imports;

import cn.hutool.core.date.DateTime;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.BizOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanEditVo;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.inter.ErpBaseService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.vo.resp.StatMonthOrderCollectionTopVo;

import java.util.Date;
import java.util.List;

public interface ErpService extends ErpBaseService {


    /**
     * 采购订单提交逻辑
     *
     * @param id              采购订单ID
     * @param purchaseOrderVo 采购订单数据
     */
    default void performBusinessLogic(Long id, BizPurchaseOrderVo purchaseOrderVo) {

    }


    /**
     * 生产任务单提交逻辑
     *
     * @param approvalReqVo 生产任务单提交入参
     */
    default void performBusinessLogic(BizProductionOrderApprovalReqVo approvalReqVo) {

    }


    /**
     * 内销订单提交逻辑
     *
     * @param approvalReqVo 内销订单入参
     */
    default void performBusinessLogic(BizOrderApprovalReqVo approvalReqVo) {

    }

    /**
     * 出口订单提交逻辑
     *
     * @param orderUpsertVo 出口订单入参
     */
    default void performBusinessLogic(BizExportOrderUpsertVo orderUpsertVo) {

    }

    default void performBusinessLogic(BizSupplyPlanBase supplyPlanBase, BizSupplyPlanEditVo editVo) {

    }

    /**
     * 每日战报（员工）数据获取
     *
     * @return 每日战报（员工）数据获取
     */
    List<StatTimeOrderCollection> employeeDailyReport(Date start, Date end);

    /**
     * 团队每日战报数据获取
     *
     * @return 团队每日战报数据获取
     */
    List<StatTimeOrderCollection> statDailyReportVoBaseResult(Date start, Date end);

    List<StatMonthOrderCollectionTopVo> top(Long orgId, DateTime beginOfMonth);

    default void claimDown(Long id) {

    }

    default void cancelClaim(FmsCollectionClaim byId, List<FmsCollectionClaimRelate> allRelateList, SecurityUserInfo user) {

    }
}

