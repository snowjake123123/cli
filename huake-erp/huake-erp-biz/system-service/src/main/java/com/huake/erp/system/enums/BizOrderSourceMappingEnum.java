package com.huake.erp.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.ad.entity.BizAdApply;
import com.huake.erp.asset.entity.AssetCategory;
import com.huake.erp.asset.entity.AssetDisposeOrder;
import com.huake.erp.asset.entity.AssetEntryOrder;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.entity.AssetReturnOrder;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.entity.BizOaAnnouncement;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoConferenceTemplate;
import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPublicDocCategory;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskTemplate;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInvoiceNotificationOld;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.entity.FmsRepaymentBillBase;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.entity.HrEmployeeRegularApplyBase;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.entity.HrGradeApplication;
import com.huake.erp.hr.entity.HrGradeArchive;
import com.huake.erp.hr.entity.HrGradeChannel;
import com.huake.erp.hr.entity.HrGradeEvaluation;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfIndicatorBaseInfo;
import com.huake.erp.hr.entity.SysPostSeq;
import com.huake.erp.hr.entity.interview.RecruitInterviewManagement;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.entity.recruit.RecruitPlanBase;
import com.huake.erp.hr.entity.recruit.RecruitResumeManage;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.ContractTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.system.entity.SysContract;
import com.huake.erp.model.system.entity.SysContractCategory;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.entity.SysProductAttribute;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.product.entity.PdBom;
import com.huake.erp.product.entity.PdHandbook;
import com.huake.erp.product.entity.PdImgAlbum;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsExpressTrans;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckPlanBase;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsTransferInOrder;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 单据表名字段映射枚举
 *
 * @author xiaokang
 * @since 2024-12-04
 */
@Getter
public enum BizOrderSourceMappingEnum {

    EXPORT_ORDER(BizExportOrderBase.class, BizSourceBillTypeEnum.EXPORT_ORDER, "id", "code", "document_status", null),

    DOMESTIC_ORDER(BizDomesticOrderBase.class, BizSourceBillTypeEnum.DOMESTIC_ORDER, "order_id", "order_code", "order_status", null),

    ONLINE_ORDER(BizEcommerceOrderBase.class, BizSourceBillTypeEnum.ONLINE_ORDER, "order_id", "order_code", "order_status", "order_type"),

    CROSS_BORDER_ORDER(BizEcommerceOrderBase.class, BizSourceBillTypeEnum.CROSS_BORDER_ORDER, "order_id", "order_code", "order_status", "order_type"),

    ECOMMERCE_OUTBOUND_SHEET(BizEcommerceOutboundBase.class, BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET, "bill_id", "bill_code", "bill_status", null),

    PURCHASE_ORDER(BizPurchaseOrderBase.class, BizSourceBillTypeEnum.PURCHASE_ORDER, "order_id", "order_code", "order_status", null),

    PURCHASE_CHANGE_ORDER(BizPurchaseOrderChange.class, BizSourceBillTypeEnum.PURCHASE_CHANGE_ORDER, "id", "change_code", "order_status", null),

    SALE_CHANGE_ORDER(BizSaleOrderChange.class, BizSourceBillTypeEnum.SALE_CHANGE_ORDER, "id", "change_code", "order_status", null),

    CONTRACT_CATEGORY_ADMINISTRATIVE(SysContractCategory.class, BizSourceBillTypeEnum.CONTRACT_CATEGORY_ADMINISTRATIVE, "category_id", "category_code", "", "contract_type"),
    CONTRACT_CATEGORY_BUSINESS(SysContractCategory.class, BizSourceBillTypeEnum.CONTRACT_CATEGORY_BUSINESS, "category_id", "category_code", "", "contract_type"),
    CONTRACT_CATEGORY_COMMERCIAL(SysContractCategory.class, BizSourceBillTypeEnum.CONTRACT_CATEGORY_COMMERCIAL, "category_id", "category_code", "", "contract_type"),
    CONTRACT_ADMINISTRATIVE(SysContract.class, BizSourceBillTypeEnum.CONTRACT_ADMINISTRATIVE, "contract_id", "contract_code", "archive_status", "contract_type"),
    CONTRACT_BUSINESS(SysContract.class, BizSourceBillTypeEnum.CONTRACT_BUSINESS, "contract_id", "contract_code", "archive_status", "contract_type"),
    CONTRACT_COMMERCIAL(SysContract.class, BizSourceBillTypeEnum.CONTRACT_COMMERCIAL, "contract_id", "contract_code", "archive_status", "contract_type"),

    /**
     * 供货计划单
     */
    SUPPLY_PLAN(BizSupplyPlanBase.class, BizSourceBillTypeEnum.SUPPLY_PLAN, "id", "code", "status", null),

    SALES_INQUIRY_SHEET(BizSaleInquirySheet.class, BizSourceBillTypeEnum.SALES_INQUIRY_SHEET, "inquiry_id", "sheet_code", "sheet_status", null),

    PURCHASE_INQUIRY_SHEET(BizPurInquirySheet.class, BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET, "inquiry_id", "sheet_code", "sheet_status", null),

    INQ_SALE_INQUIRY(InqSaleInquiry.class, BizSourceBillTypeEnum.INQ_SALE_INQUIRY, "inquiry_id", "sheet_code", "sheet_status", null),

    INQ_PUR_INQUIRY(InqPurInquirySheet.class, BizSourceBillTypeEnum.INQ_PUR_INQUIRY, "inquiry_id", "sheet_code", "sheet_status", null),

    SALES_QUOTATION_SHEET(BizSaleQuotationSheetBase.class, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET, "quotation_id", "sheet_code", "sheet_status", null),

    ORG_DEPT(SysDept.class, BizSourceBillTypeEnum.ORG_DEPT, "dept_id", "dept_code", "dept_status", null),

    ORG_POST(SysPost.class, BizSourceBillTypeEnum.ORG_POST, "post_id", "post_code", "post_status", null),

    ORG_USER(SysUser.class, BizSourceBillTypeEnum.ORG_USER, "user_id", "user_code", "user_status", null),

    ORG_WAREHOUSE(SysWarehouse.class, BizSourceBillTypeEnum.ORG_WAREHOUSE, "warehouse_id", "warehouse_code", "warehouse_status", null),

    EXPRESS_SHIPPING(WmsExpressTrans.class, BizSourceBillTypeEnum.EXPRESS_SHIPPING, "trans_id", "trans_code", "trans_status", null),

    OTHER_OUT_ORDER(WmsOtherOutOrder.class, BizSourceBillTypeEnum.OTHER_OUT_ORDER, "other_id", "bill_code", "bill_status", "bill_type"),

    PURCHASE_RETURN(BizSupplyReturn.class, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER, "id", "bill_code", "bill_status", "bill_type"),

    PRODUCTION_RETURN(BizSupplyReturn.class, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER, "id", "bill_code", "bill_status", "bill_type"),

    SUPPLIER(BpSupplierArchivesBase.class, BizSourceBillTypeEnum.SUPPLIER, "supplier_id", "supplier_code", "status", null),

    SUPPLIER_CATE(BpCategory.class, BizSourceBillTypeEnum.SUPPLIER_CATE, "category_id", "category_code", null, "obj_type"),

    CARRIER_CATE(BpCategory.class, BizSourceBillTypeEnum.CARRIER_CATE, "category_id", "category_code", null, "obj_type"),

    CORRESPONDENT_CATE(BpCategory.class, BizSourceBillTypeEnum.CORRESPONDENT_CATE, "category_id", "category_code", null, "obj_type"),

    CARRIER(BpCarrierArchivesBase.class, BizSourceBillTypeEnum.CARRIER, "carrier_id", "carrier_code", "status", null),

    CORRESPONDENT(BpDealingsArchivesBase.class, BizSourceBillTypeEnum.CORRESPONDENT, "dealings_id", "dealings_code", "status", null),

    SALE_RETURN_ORDER(BizSaleReturnOrder.class, BizSourceBillTypeEnum.SALES_RETURN_ORDER, "id", "bill_code", "bill_status", null),

    AFTER_SALES(BizAfterSalesOrder.class, BizSourceBillTypeEnum.AFTER_SALES_ORDER, "id", "bill_code", "bill_status", null),

    OUTBOUND_SHEET(WmsOutboundDeliveryBase.class, BizSourceBillTypeEnum.OUTBOUND_SHEET, "bill_id", "bill_code", "bill_status", null),
    CONFERENCE_TEMPLATE(CoConferenceTemplate.class, BizSourceBillTypeEnum.CONFERENCE_TEMPLATE, "template_id", "template_code", "", null),

    CONFERENCE_RESERVATION(CoConferenceBaseInfo.class, BizSourceBillTypeEnum.CONFERENCE_RESERVATION, "id", "code", "status", null),

    PD_IMG_ALBUM(PdImgAlbum.class, BizSourceBillTypeEnum.PD_IMG_ALBUM, "album_id", "album_code", "", null),

    MAIN_INDUSTRY(ProductMainIndustry.class, BizSourceBillTypeEnum.MAIN_INDUSTRY, "industry_id", "industry_code", "", null),
    DECLARATION_DOCUMENTS(WmsDeclarationDocumentsBase.class, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS, "document_id", "document_code", "document_status", null),
    PACKING_SHEET(WmsPackingBase.class, BizSourceBillTypeEnum.PACKING_SHEET, "packing_id", "bill_code", "bill_status", null),
    INPUT_INVOICE(FmsInputInvoice.class, BizSourceBillTypeEnum.INPUT_INVOICE, "invoice_id", "invoice_code", "bill_status", null),
    INVOICE_NOTIFICATION(FmsInvoiceNotificationOld.class, BizSourceBillTypeEnum.INVOICE_NOTIFICATION, "invoice_id", "invoice_code", "order_status", null),
    OUTPUT_INVOICE(FmsOutputInvoice.class, BizSourceBillTypeEnum.OUTPUT_INVOICE, "invoice_id", "invoice_code", "bill_status", null),
    PLAN_MANAGE(CoPlanManage.class, BizSourceBillTypeEnum.PLAN_MANAGE, "plan_id", "plan_code", "", null),
    TASK_TEMPLATE(CoTaskTemplate.class, BizSourceBillTypeEnum.TASK_TEMPLATE, "template_id", "template_code", "enable", null),

    ENTRY_SHEET(WmsEntryBase.class, BizSourceBillTypeEnum.ENTRY_SHEET, "entry_id", "bill_code", "bill_status", null),
    OTHER_ENTRY_ORDER(WmsOtherInOrder.class, BizSourceBillTypeEnum.OTHER_ENTRY_ORDER, "other_id", "bill_code", "bill_status", "bill_type"),
    IN_QUALITY_INSPECTION(WmsInQualityInspection.class, BizSourceBillTypeEnum.IN_QUALITY_INSPECTION, "inspection_id", "inspection_code", "inspection_status", null),
    OUTBOUND_INSPECTION_SHEET(WmsOutQualityInspection.class, BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET, "inspection_id", "inspection_code", "inspection_status", null),
    TRANSFER_IN_ORDER(WmsTransferInOrder.class, BizSourceBillTypeEnum.TRANSFER_IN_ORDER, "order_id", "order_code", "order_status", null),
    TRANSFER_OUT_ORDER(WmsTransferOutOrder.class, BizSourceBillTypeEnum.TRANSFER_OUT_ORDER, "order_id", "order_code", "order_status", null),
    INVENTORY_CHECK_SHEET(WmsInventoryCheckBillBase.class, BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET, "check_id", "check_code", "check_state", null),
    INVENTORY_CHECK_PLAN(WmsInventoryCheckPlanBase.class, BizSourceBillTypeEnum.INVENTORY_CHECK_PLAN, "plan_id", "plan_code", "plan_state", null),
    PUBLIC_DOCUMENT(CoPublicDocument.class, BizSourceBillTypeEnum.PUBLIC_DOCUMENT, "document_id", "code", null, null),
    PUBLIC_DOCUMENT_CATEGORY(CoPublicDocCategory.class, BizSourceBillTypeEnum.PUBLIC_DOCUMENT_CATEGORY, "category_id", "category_code", null, null),

    /**
     * 产品档案
     */
    PRODUCT_ARCHIVES(PdInfoSpu.class, BizSourceBillTypeEnum.PRODUCT_ARCHIVES, "pd_id", "pd_code", "pd_type", null),

    /**
     * 产品手册
     */
    PD_HANDBOOK(PdHandbook.class, BizSourceBillTypeEnum.PD_HANDBOOK, "id", "file_code", "status", null),

    /**
     * 产品属性
     */
    PRODUCT_ATTRIBUTE(SysProductAttribute.class, BizSourceBillTypeEnum.PRODUCT_ATTRIBUTE, "attribute_id", "attribute_code", "attribute_status", null),

    /**
     * 订单条款
     */
    ORDER_CLAUSE(SysOrderClause.class, BizSourceBillTypeEnum.ORDER_CLAUSE, "clause_id", "clause_code", "clause_status", null),

    /**
     * 打印模板
     */
    PRINT_TEMPLATE(SysPrintTemplate.class, BizSourceBillTypeEnum.PRINT_TEMPLATE, "template_id", "template_code", "template_status", null),

    /**
     * 入库提醒单
     */
    WAREHOUSING_REMINDER_SHEET(BizInventoryReminderOrder.class, BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET, "notice_id", "order_code", "order_status", null),

    /**
     * 工厂发货单
     */
    FACTORY_INVOICE_SHEET(BizFactoryInvoiceOrder.class, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET, "notice_id", "order_code", "order_status", null),

    /**
     * 入库通知单
     */
    ARRIVAL_NOTICE(BizArrivalWarnBase.class, BizSourceBillTypeEnum.ARRIVAL_NOTICE, "id", "bill_code", "bill_status", null),

    /**
     * 生产任务单
     */

    PRODUCTION_TASK_SHEET(BizProductionOrderBase.class, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET, "id", "order_code", "order_status", null),
    /**
     * 我的文档
     */
    COLLABORATIVE_OFFICE_DOCUMENTS(CoDocument.class, BizSourceBillTypeEnum.COLLABORATIVE_OFFICE_DOCUMENTS, "document_id", "code", null, null),
    /**
     * 物流结算单
     */
    WMS_SETTLEMENT(WmsSettlementBase.class, BizSourceBillTypeEnum.WMS_SETTLEMENT, "settlement_id", "bill_code", "bill_status", null),
    /**
     * 外汇到账单
     */
    FOREIGN_EXCHANGE_TO_BILL(FmsForeignExchangeToBill.class, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL, "order_id", "order_code", "order_status", "order_type"),
    /**
     * 收款单
     */
    COLLECTION_BILL(FmsCollectionClaim.class, BizSourceBillTypeEnum.RECEIPT, "order_id", "order_code", "order_status", "order_type"),
    /**
     * 开票申请单
     */
    INVOICING_APPLICATION(FmsInvoicingApplication.class, BizSourceBillTypeEnum.INVOICING_APPLICATION, "application_id", "code", "document_status", null),

    TASK(CoTaskManage.class, BizSourceBillTypeEnum.TASK, "task_id", "task_code", "state", null),

    CUSTOMER(CrmCustomerBase.class, BizSourceBillTypeEnum.CUSTOMER, "customer_id", "customer_code", "customer_status", null),

    OTHER_RECEIPT(FmsOtherReceiptBase.class, BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT, "id", "code", "document_status", null),

    OTHER_PAYMENT_DOCUMENT(FmsOtherPaymentReceipt.class, BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT, "id", "code", "document_status", "bill_type"),

    PAYMENT_BILL(FmsPaymentBillBase.class, BizSourceBillTypeEnum.PAYMENT_BILL, "bill_id", "bill_code", "bill_status", null),

    PAYMENT_APPLY_BILL(FmsPaymentApplyBillBase.class, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL, "bill_id", "bill_code", "bill_status", null),

    COLLECTION_CLAIM_FORM(FmsCollectionClaim.class, BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM, "order_id", "order_code", "order_status", "order_type"),

    EXPENSE_APPLY_ORDER(FmsExpenseApply.class, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER, "apply_id", "apply_code", "apply_status", "bill_type"),
    /**
     * 考核方案
     */
    PERF_SCHEME(PerfSchemeBase.class, BizSourceBillTypeEnum.PERF_SCHEME, "scheme_id", "code", "status", null),
    /**
     * 绩效评估
     */
    PERF_EVALUATION(PerfEvaluation.class, BizSourceBillTypeEnum.PERF_EVALUATION, "evaluation_id", "evaluation_code", "evaluation_status", null),
    /**
     * 考核指标
     */
    ASSESSMENT_INDEX(PerfIndicatorBaseInfo.class, BizSourceBillTypeEnum.ASSESSMENT_INDEX, "indicator_id", "code", "status", null),
    /**
     * 绩效复审
     */
    PERF_REVIEW(PerfReviewBase.class, BizSourceBillTypeEnum.PERF_REVIEW, "id", "code", "status", null),

    TRAVEL_EXPENSE_APPLY_ORDER(FmsExpenseApply.class, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER, "apply_id", "apply_code", "apply_status", "bill_type"),

    BO_CLUE_BASE(BoClueBase.class, BizSourceBillTypeEnum.CLUE, "clue_id", "clue_code", "clue_status", null),

    RECRUIT_RESUME_MANAGE(RecruitResumeManage.class, BizSourceBillTypeEnum.RECRUIT_RESUME_MANAGE, "id", "code", "seek_status", null),
    /**
     * 退款申请单
     */
    REFUND_APPLY_BILL(FmsRefundApplyBillBase.class, BizSourceBillTypeEnum.REFUND_APPLY_BILL, "bill_id", "bill_code", "bill_status", null),
    /**
     * 借款单
     */
    BORROW_MONEY_BILL(FmsBorrowMoneyBillBase.class, BizSourceBillTypeEnum.BORROW_MONEY_BILL, "bill_id", "bill_code", "bill_status", null),
    /**
     * 还款单
     */
    REPAYMENT_BILL(FmsRepaymentBillBase.class, BizSourceBillTypeEnum.REPAYMENT_BILL, "bill_id", "bill_code", "bill_status", null),
    /**
     * 人才档案
     */
    TALENT_FILE_MANAGE(RecruitTalentFile.class, BizSourceBillTypeEnum.TALENT_FILE_MANAGE, "id", "code", null, null),
    /**
     * 录取通知
     */
    OFFER_LETTER(RecruitOfferLetter.class, BizSourceBillTypeEnum.OFFER_LETTER, "id", "code", "status", null),
    /**
     * 招聘计划
     */
    RECRUIT_PLAN(RecruitPlanBase.class, BizSourceBillTypeEnum.RECRUIT_PLAN, "id", "code", "status", null),
    /**
     * 面试管理
     */
    INTERVIEW_MANAGEMENT(RecruitInterviewManagement.class, BizSourceBillTypeEnum.INTERVIEW_MANAGEMENT, "id", "code", "status", null),
    /**
     * 出运计划单
     */
    WMS_INVOICE_SHEET(WmsInvoiceBase.class, BizSourceBillTypeEnum.WMS_INVOICE_SHEET, "invoice_id", "bill_code", "bill_status", null),
    /**
     * BOM清单
     */
    BOM(PdBom.class, BizSourceBillTypeEnum.BOM, "bom_id", "bom_code", "bom_status", null),

    /**
     * 产品分类
     */
    PRODUCT_CATEGORY(ProductCategory.class, BizSourceBillTypeEnum.PRODUCT_CATEGORY, "category_id", "category_code", "", null),
    /**
     * 生产入库单
     */
    PRODUCTION_ENTRY_SHEET(PmProductionEntry.class, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET, "entry_id", "bill_code", "bill_status", null),
    /**
     * 生产领料单
     */
    PRODUCTION_MATERIAL(PmProductionRequisition.class, BizSourceBillTypeEnum.PRODUCTION_MATERIAL, "requisition_id", "bill_code", "bill_status", null),
    /**
     * 退货入库单
     */
    PRODUCTION_RETURN_ENTRY_SHEET(PmProductionReturnEntry.class, BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET, "entry_id", "bill_code", "bill_status", null),
    /**
     * 通知公告
     */
    ANNOUNCEMENT(BizOaAnnouncement.class, BizSourceBillTypeEnum.ANNOUNCEMENT, "announcement_id", "notice_code", "status", null),
    OUTSOURCING_ENTRY_SHEET(PmOutsourcingEntry.class, BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET, "entry_id", "bill_code", "bill_status", null),
    OUTSOURCING_ORDER(PmOutsourcingOrder.class, BizSourceBillTypeEnum.OUTSOURCING_ORDER, "order_id", "bill_code", "bill_status", null),
    OUTSOURCING_ISSUE(PmOutsourcingIssue.class, BizSourceBillTypeEnum.OUTSOURCING_ISSUE, "issue_id", "bill_code", "bill_status", null),
    OUTSOURCING_PACKING(PmOutsourcingPackingBase.class, BizSourceBillTypeEnum.OUTSOURCING_PACKING, "order_id", "bill_code", "bill_status", null),
    OUTSOURCING_OUTBOUND(PmOutsourcingOutbound.class, BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND, "outbound_id", "bill_code", "bill_status", null),
    SALE_RETURN_ENTRY_SHEET(WmsSaleReturnEntry.class, BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET, "entry_id", "bill_code", "bill_status", null),
    CUSTOM_FORM_APPLY(null, BizSourceBillTypeEnum.CUSTOM_FORM_APPLY, "id", "code", "bill_status", null, "sys_custom_form_apply"),
    RETURN_OUTBOUND_DELIVERY(WmsReturnOutboundDelivery.class, BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY, "bill_id", "bill_code", "bill_status", null),
    /**
     * 邮件营销活动
     */
    EDM_UMAIL_CAMPAIGN(EdmUmailCampaign.class, BizSourceBillTypeEnum.EDM_UMAIL_CAMPAIGN, "id", "code", "status", null),
    /**
     * 员工档案
     */
    EMPLOYEE_FILE(HrEmployeeFileBase.class, BizSourceBillTypeEnum.EMPLOYEE_FILE, "id", "employee_code", "", null),
    EMPLOYEE_ONBOARD(HrEmployeeOnboardBase.class, BizSourceBillTypeEnum.EMPLOYEE_ONBOARD, "id", "onboard_code", "", null),
    EMPLOYEE_REGULAR_APPLY(HrEmployeeRegularApplyBase.class, BizSourceBillTypeEnum.EMPLOYEE_REGULAR_APPLY, "id", "regular_code", "", null),
    /**
     * 员工调动
     */
    EMPLOYEE_TRANSFER(HrEmployeeTransferApply.class, BizSourceBillTypeEnum.EMPLOYEE_TRANSFER, "id", "code", null, null),
    /**
     * 员工离职
     */
    EMPLOYEE_LEAVE(HrEmployeeLeaveApply.class, BizSourceBillTypeEnum.EMPLOYEE_LEAVE, "id", "code", null, null),
    /**
     * 岗位序列
     */
    POST_SEQ(SysPostSeq.class, BizSourceBillTypeEnum.POST_SEQ, "id", "seq_code", "", null),
    /**
     * 职级通道
     */
    GRADE_CHANNEL(HrGradeChannel.class, BizSourceBillTypeEnum.GRADE_CHANNEL, "id", "channel_code", "", null),
    /**
     * 职级
     */
    GRADE_LEVEL(HrGradeLevel.class, BizSourceBillTypeEnum.GRADE_LEVEL, "id", "level_code", "", null),
    /**
     * 广告申请单
     */
    AD_APPLY(BizAdApply.class, BizSourceBillTypeEnum.AD_APPLY, "apply_id", "apply_no", "status", null),
    /**
     * 通用职级标准
     */
    GENERAL_RANK_STANDARDS(HrGradeStandard.class, BizSourceBillTypeEnum.GENERAL_RANK_STANDARDS, "id", "standard_code", "", null),
    /**
     * 岗位职级标准
     */
    POSITION_RANK_STANDARDS(HrGradePostStandard.class, BizSourceBillTypeEnum.POSITION_RANK_STANDARDS, "id", "standard_code", "", null),
    /**
     * 职级档案
     */
    RANK_FILES(HrGradeArchive.class, BizSourceBillTypeEnum.RANK_FILES, "id", "archive_code", "", null),
    /**
     * 职级申请
     */
    RANK_APPLICATION(HrGradeApplication.class, BizSourceBillTypeEnum.RANK_APPLICATION, "id", "application_code", "", null),
    /**
     * 职级评估
     */
    RANK_EVALUATION(HrGradeEvaluation.class, BizSourceBillTypeEnum.RANK_EVALUATION, "id", "evaluation_code", "", null),
    /**
     * 参展计划
     */
    MARKETING_EXHIBITION_PLAN(null, BizSourceBillTypeEnum.MARKETING_EXHIBITION_PLAN,
            "id", "plan_code", "plan_status", null, "marketing_exhibition_plan"),
    /**
     * 展会拜访记录
     */
    MARKETING_EXHIBITION_VISIT(null, BizSourceBillTypeEnum.MARKETING_EXHIBITION_VISIT,
            "id", "id", "archive_status", null, "marketing_exhibition_visit_record"),
    /**
     * 面谈管理
     */
    HR_TALK(HrTalkTask.class, BizSourceBillTypeEnum.HR_TALK, "id", "code", "status", null),

    /**
     * 资产档案
     */
    ASSET_INFO(AssetInfo.class, BizSourceBillTypeEnum.ASSET_INFO, "asset_id", "bill_code", "", null),
    /**
     * 资产采购单
     */
    ASSET_PURCHASE_ORDER(AssetPurchaseOrder.class, BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER, "purchase_order_id", "bill_code", "", null),
    /**
     * 资产入库单
     */
    ASSET_ENTRY_ORDER(AssetEntryOrder.class, BizSourceBillTypeEnum.ASSET_ENTRY_ORDER, "entry_id", "bill_code", "", null),
    /**
     * 资产分类
     */
    ASSET_CATEGORY(AssetCategory.class, BizSourceBillTypeEnum.ASSET_CATEGORY, "category_id", "bill_code", "", null),
    /**
     * 标准规格物
     */
    ASSET_STANDARD(AssetStandardItem.class, BizSourceBillTypeEnum.ASSET_STANDARD, "standard_item_id", "bill_code", "", null),
    /**
     * 资产领用单
     */
    ASSET_RECEIVE_ORDER(AssetReceiveOrder.class, BizSourceBillTypeEnum.ASSET_RECEIVE_ORDER, "receive_order_id", "bill_code", "", null),
    /**
     * 资产归还单
     */
    ASSET_RETURN_ORDER(AssetReturnOrder.class, BizSourceBillTypeEnum.ASSET_RETURN_ORDER, "return_order_id", "bill_code", "", null),
    /**
     * 资产处置单
     */
    ASSET_DISPOSE_ORDER(AssetDisposeOrder.class, BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER, "dispose_order_id", "bill_code", "", null),

    /**
     * 考勤五类申请均以公共申请主表承载单号，申请类型仅用于业务分流。
     */
    ATTENDANCE_LEAVE_APPLY(null, BizSourceBillTypeEnum.ATTENDANCE_LEAVE_APPLY,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_OUT_APPLY(null, BizSourceBillTypeEnum.ATTENDANCE_OUT_APPLY,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_TRAVEL_APPLY(null, BizSourceBillTypeEnum.ATTENDANCE_TRAVEL_APPLY,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_OVERTIME_APPLY(null, BizSourceBillTypeEnum.ATTENDANCE_OVERTIME_APPLY,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_PATCH_APPLY(null, BizSourceBillTypeEnum.ATTENDANCE_PATCH_APPLY,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_FIELD_PUNCH(null, BizSourceBillTypeEnum.ATTENDANCE_FIELD_PUNCH,
            "punch_event_id", "bill_code", "approval_status", null, "hr_att_field_punch_apply"),
    ATTENDANCE_LEAVE_CANCEL(null, BizSourceBillTypeEnum.ATTENDANCE_LEAVE_CANCEL,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_OUT_CANCEL(null, BizSourceBillTypeEnum.ATTENDANCE_OUT_CANCEL,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_TRAVEL_CANCEL(null, BizSourceBillTypeEnum.ATTENDANCE_TRAVEL_CANCEL,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_OVERTIME_CANCEL(null, BizSourceBillTypeEnum.ATTENDANCE_OVERTIME_CANCEL,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    ATTENDANCE_PATCH_CANCEL(null, BizSourceBillTypeEnum.ATTENDANCE_PATCH_CANCEL,
            "id", "bill_code", "business_status", null, "hr_att_apply"),
    /**
     * 考勤确认凭证编码查重走统一业务表映射。
     */
    ATTENDANCE_CONFIRM_CERT(null, BizSourceBillTypeEnum.HR_ATT_CONFIRM_CERT,
            "id", "cert_no", "cert_status", null, "hr_att_confirm_cert"),

    /**
     * 工作报告中心
     */
    WORK_REPORT(CoWrRecord.class, BizSourceBillTypeEnum.WORK_REPORT, "record_id", "code", "status", null);
    /**
     * 单据实体映射类，要求必须有@TableName、@TableId字段标识表名和主键
     */
    private final Class<?> objClass;

    /**
     * 单据类型
     */
    private final BizSourceBillTypeEnum billTypeEnum;

    /**
     * 主键字段列名 驼峰命名，和数据库字段名保持一致
     */
    private final String primaryKeyColumnName;

    /**
     * 编码字段列名 驼峰命名，和数据库字段名保持一致
     */
    private final String codeColumnName;

    /**
     * 状态字段列名 驼峰命名，和数据库字段名保持一致
     */
    private final String statusColumnName;

    /**
     * 类型字段列名 驼峰命名，和数据库字段名保持一致 部分单据如其他出库单、其他入库单共用一张表，通过单据类型字段区分
     */
    private final String billTypeColumnName;

    /**
     * 表名，跨模块无法直接引用实体时显式指定
     */
    private final String tableName;

    BizOrderSourceMappingEnum(Class<?> objClass,
                              BizSourceBillTypeEnum billTypeEnum,
                              String primaryKeyColumnName,
                              String codeColumnName,
                              String statusColumnName,
                              String billTypeColumnName) {
        this(objClass, billTypeEnum, primaryKeyColumnName, codeColumnName, statusColumnName, billTypeColumnName, null);
    }

    BizOrderSourceMappingEnum(Class<?> objClass,
                              BizSourceBillTypeEnum billTypeEnum,
                              String primaryKeyColumnName,
                              String codeColumnName,
                              String statusColumnName,
                              String billTypeColumnName,
                              String tableName) {
        this.objClass = objClass;
        this.billTypeEnum = billTypeEnum;
        this.primaryKeyColumnName = primaryKeyColumnName;
        this.codeColumnName = codeColumnName;
        this.statusColumnName = statusColumnName;
        this.billTypeColumnName = billTypeColumnName;
        this.tableName = tableName;
    }

    public String getTableName() {
        if (CharSequenceUtil.isNotBlank(tableName)) {
            return tableName;
        }
        if (objClass == null) {
            throw new ServiceException(CommonErrorCode.ORDER_TYPE_ENUM_TYPE_NOT_EXIST, billTypeEnum.getDesc());
        }
        TableName annotation = objClass.getAnnotation(TableName.class);
        if (annotation == null || CharSequenceUtil.isBlank(annotation.value())) {
            throw new ServiceException(CommonErrorCode.ORDER_TYPE_ENUM_TYPE_NOT_EXIST, billTypeEnum.getDesc());
        }
        return annotation.value();
    }

    /**
     * 获取编号查重使用的类型值；合同分类的合同类型与单据类型枚举值不同。
     */
    public Integer getBillTypeColumnValue() {
        return switch (this) {
            case CONTRACT_CATEGORY_ADMINISTRATIVE -> ContractTypeEnum.ADMINISTRATIVE.getValue();
            case CONTRACT_CATEGORY_BUSINESS -> ContractTypeEnum.BUSINESS.getValue();
            case CONTRACT_CATEGORY_COMMERCIAL -> ContractTypeEnum.COMMERCIAL.getValue();
            default -> billTypeEnum.getValue();
        };
    }


    /**
     * 主要用来检测是否有单据类型重复
     */
    private static final Map<BizSourceBillTypeEnum, BizOrderSourceMappingEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizOrderSourceMappingEnum::getBillTypeEnum, Function.identity()));


    /**
     * 获取枚举
     *
     * @param billTypeEnum 值
     * @return 枚举
     */
    public static BizOrderSourceMappingEnum getByBillTypeEnum(BizSourceBillTypeEnum billTypeEnum) {
        return Arrays.stream(BizOrderSourceMappingEnum.values()).filter(item -> item.getBillTypeEnum().equals(billTypeEnum)).findFirst()
                .orElseThrow(() -> new ServiceException(CommonErrorCode.ORDER_TYPE_ENUM_TYPE_NOT_EXIST, billTypeEnum.getDesc()));
    }


    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder();
        for (BizOrderSourceMappingEnum orderSourceMappingEnum : BizOrderSourceMappingEnum.values()) {
            sb.append("select ");
            String tableName = orderSourceMappingEnum.getTableName();
            String codeColumnName = orderSourceMappingEnum.getCodeColumnName();
            String typeColumnName = orderSourceMappingEnum.getBillTypeColumnName();
            sb.append(codeColumnName);
            sb.append(", count(1) as nn from ").append(tableName).append(" group by tenant_id, org_id, ").append(codeColumnName);
            if (CharSequenceUtil.isNotBlank(typeColumnName)) {
                sb.append(", ").append(typeColumnName);
            }
            sb.append(" having nn > 1;");
            sb.append("\n");
        }
        System.out.println(sb);
    }
}
