package com.huake.erp.system.service;

import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 组织本位币冻结与业务数据范围服务（GGXM-2285）。
 * 冻结仅存在于切换执行窗口（批次状态 执行中/恢复中），由切换执行器与恢复流程控制起止；
 * 业务数据范围扫描用于切换前置限制：默认只有无业务单据组织允许切换，显式开启后保留受控切换。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Service
@Slf4j
public class OrgBaseCurrencyLockService {

    /**
     * 业务数据范围主业务表清单（TDD 5.2，含 org_id 维度的主表）。
     * biz_cost / biz_order_trans_plan / fms_collection_claim_relate 无 org_id 列，由父单扫描覆盖；
     * wms_invoice_base / wms_settlement_base 2026-10-14 第三轮审计补入（bc_* 本位币列成体系落库）；
     * wms_other_base 2026-10-14 完备性核对补入（其他出入库遗留主表：wms_store_product 成本列在
     * 重算清单但主表不依赖任何订单）；发布门禁补齐新版其他出入库、生产委外等主单及成本层/池/结转。
     */
    private static final List<String> LOCK_SCOPE_TABLES = List.of(
            "biz_sale_quotation_sheet",
            "biz_domestic_order_base",
            "biz_export_order_base",
            "biz_ecommerce_order_base",
            "biz_purchase_order_base",
            "fms_input_invoice",
            "fms_output_invoice",
            "fms_payment_apply_bill_base",
            "fms_payment_bill_base",
            "fms_other_payment_receipt",
            "fms_other_receipt_base",
            "fms_borrow_money_bill_base",
            "fms_expense_apply",
            "fms_refund_apply_bill_base",
            "fms_collection_claim",
            "wms_express_trans",
            "wms_invoice_base",
            "wms_settlement_base",
            "wms_outbound_delivery_base",
            "marketing_ad_apply",
            "marketing_ad_ledger",
            "marketing_ad_material",
            "biz_production_order_base",
            "pm_production_entry",
            "wms_other_base",
            "sale_quota_company",
            "sale_quota_dept",
            "sale_quota_emp",
            "sale_quota_param",
            "biz_sale_inquiry_sheet",
            "biz_pur_inquiry_sheet",
            "biz_inq_sale_inquiry",
            "biz_inq_pur_inquiry_sheet",
            "biz_domestic_order_base_version",
            "biz_export_order_base_version",
            "biz_purchase_order_base_version",
            "biz_sale_order_change",
            "biz_purchase_order_change",
            "biz_sale_reconciliation",
            "biz_giveaway_order_base",
            "biz_return_order",
            "biz_sale_return_order",
            "biz_supply_plan_base",
            "biz_supply_return",
            "biz_after_sales_order",
            "biz_receipt_notice_order",
            "biz_arrival_warn_base",
            "biz_factory_invoice_order",
            "biz_ecommerce_outbound_base",
            "biz_order_trans_plan_card",
            "biz_order_trans_plan_edit_record",
            "fms_invoice_notification",
            "fms_invoicing_application",
            "fms_repayment_bill_base",
            "fms_invoice_stub",
            "wms_entry_base",
            "wms_return_outbound_delivery",
            "wms_sale_return_entry",
            "wms_other_in_order",
            "wms_other_out_order",
            "wms_transfer_in_order",
            "wms_transfer_out_order",
            "wms_inventory_check_base",
            "wms_inventory_check_plan",
            "wms_packing_base",
            "wms_boxing_order_base",
            "wms_in_quality_inspection",
            "wms_out_quality_inspection",
            "wms_declaration_order_base",
            "wms_declaration_contract_base",
            "wms_declaration_documents_base",
            "wms_declaration_elements_base",
            "wms_declaration_entrust_base",
            "wms_commercial_invoice_base",
            "wms_inventory_cost_layer",
            "wms_inventory_cost_pool",
            "wms_inventory_cost_settlement",
            "wms_inv_base",
            "pm_production_return_entry",
            "pm_production_requisition",
            "pm_outsourcing_order",
            "pm_outsourcing_entry",
            "pm_outsourcing_outbound",
            "pm_outsourcing_issue",
            "pm_outsourcing_packing_base");

    /**
     * 允许有业务单据的组织切换；默认关闭，各实例须使用相同配置并重启生效。
     */
    @Value("${erp.base-currency-switch.allow-existing-documents:false}")
    private boolean allowExistingDocuments;

    @Resource
    private SysParamSettingMapper sysParamSettingMapper;

    /**
     * 返回是否开放历史业务单据切换。
     *
     * @return true 为开放，仍需通过完整金额预检
     */
    public boolean isAllowExistingDocuments() {
        return allowExistingDocuments;
    }

    /**
     * 在受理计划和执行前统一校验业务单据限制。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @throws ServiceException 默认关闭时已有业务单据
     */
    public void assertSwitchAllowed(Long orgId, Long tenantId) {
        if (!allowExistingDocuments && existsAnyLockScopeData(orgId, tenantId)) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_DOCUMENTS_EXIST);
        }
    }

    /**
     * 查询组织是否处于本位币切换执行窗口（冻结）。
     * 以批次表状态为真源（执行中/恢复中即冻结）；business 侧拦截器另有 Redis 快路径，
     * 两侧竞态窗口由切换触发的组织互斥（进行中批次判定）兜底。
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return true=冻结中
     */
    public boolean isFrozen(Long orgId, Long tenantId) {
        return sysParamSettingMapper.countSwitchingBaseCurrencyBatch(orgId) > 0;
    }

    /**
     * 业务数据范围全量存在性扫描，不按金额、业务状态或逻辑删除筛选。
     *
     * @param orgId 组织id
     * @param tenantId 租户 ID，后台忽略租户拦截时仍显式隔离
     * @return true=任一范围主业务表存在该组织历史业务数据
     */
    public boolean existsAnyLockScopeData(Long orgId, Long tenantId) {
        return sysParamSettingMapper.countAnyBaseCurrencyLockScopeData(orgId, tenantId, LOCK_SCOPE_TABLES) > 0;
    }
}
