package com.huake.erp.model.base.constants;

/**
 * 权限前缀
 *
 * @author kimi
 * @since 2023-04-13
 **/
public final class PermissionPrefixConstants {

    /**
     * 收款认领单财务提交权限标志
     */
    public static final String FMS_CLAIM_SUBMIT_PERMISSION = "fms:fmsCollectionClaim:submit";

    /**
     * 客户回收站权限标识
     */
    public static final String CRM_RECYCLE_PERMISSION = "crm:custom:base:recycle:page";


    /**
     * 客户公海池权限标识
     */
    public static final String CRM_OPEN_POOL_LIST = "crm:openPool:list";

    /**
     * 客户客户池权限标识
     */
    public static final String CRM_CUSTOMER_POOL_LIST = "crm:customerPool:list";

    /**
     * 客户黑名单权限标识
     */
    public static final String CRM_BLACKLIST_LIST = "crm:blackList:list";

    /**
     * 私海客户权限标识
     */
    public static final String CRM_PRIVATE_ALL = "crm:private:all";

    /**
     * 私海客户待跟进权限标识
     */
    public static final String CRM_PRIVATE_FOLLOW = "crm:private:follow";

    /**
     * 私海客户未成交权限标识
     */
    public static final String CRM_PRIVATE_UNSETTLED = "crm:private:unsettled";

    /**
     * 私海客户已成交权限标识
     */
    public static final String CRM_PRIVATE_DEAL = "crm:private:deal";

    /**
     * 私海客户重点客户权限标识
     */
    public static final String CRM_PRIVATE_IMPORTANCE = "crm:private:importance";

    /**
     * 供货商列表权限标识
     */
    public static final String BP_SUPPLIER_LIST = "bp:supplier:list";
    /**
     * 承运商列表权限标识
     */
    public static final String BP_CARRIER_LIST = "bp:carrier:list";
    /**
     * 服务商列表权限标识
     */
    public static final String BP_DEALINGS_LIST = "bp:dealings:list";

    /**
     * 出口订单
     */
    public static final String BIZ_SALE_ORDER_EXPORT = "biz:export:order:base:page";

    /**
     * 报价单 未完成
     */
    public static final String BIZ_SALE_QUOTATION_SHEET_TODO = "biz:quotation:list:todo";

    /**
     * 报价单已完成
     */
    public static final String BIZ_SALE_QUOTATION_SHEET_DONE = "biz:quotation:list";

    /**
     * 内销订单
     */
    public static final String BIZ_DOMESTIC_ORDER_LIST = "biz:domestic_order:list";

    /**
     * 采购订单
     */
    public static final String BIZ_PURCHASE_ORDER_LIST = "biz:purchase:order:list";

    /**
     * 付款申请单
     */
    public static final String FMS_PAYMENT_APPLY_LIST = "fms:payment:apply:list";

    /**
     * 报关合同
     */
    public static final String DECLARATION_CONTRACT = "wms:express:manage:make:contract";
    /**
     * 报关单
     */
    public static final String DECLARATION_ORDER = "wms:express:manage:make:order";
    /**
     * 商业发票
     */
    public static final String COMMERCIAL_INVOICE = "wms:express:manage:make:invoice";
    /**
     * 装箱单
     */
    public static final String BOXING_ORDER = "wms:express:manage:make:boxing";

    /**
     * 报关单证
     */
    public static final String DECLARATION_DOCUMENTS = "wms:declaration:documents";
    /**
     * 开票通知单
     */
    public static final String INVOICE_NOTIFICATION = "fms:invoiceNotification:list";

    /**
     * 开票申请单
     */
    public static final String INVOICING_APPLICATION = "fms:invoicing:application:page";

    /**
     * BOM清单
     */
    public static final String BOM_PAGE = "bom:page";

    /**
     * 生产订单
     */
    public static final String PRODUCTION_ORDER = "biz:production:list";

    /**
     * 委外订单
     */
    public static final String OUTSOURCING_ORDER = "pm:outsourcing:order";

    /**
     * 销售询价单（新）
     */
    public static final String SALE_INQUIRY_ORDER = "inq:sale:inquiry:list";

    /**
     * 差旅报销单
     */
    public static final String FMS_TRAVEL_EXPENSE_APPLY_LIST = "fms:expense:apply:travel:page";

    private PermissionPrefixConstants() {
    }

}
