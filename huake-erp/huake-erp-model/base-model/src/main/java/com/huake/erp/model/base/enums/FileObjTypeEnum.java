package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 增加objType需给对应service实现IFileObjService 用于文件获取对应业务编码
 *
 * @author xiaokang
 * @since 2022-11-09
 */
@Getter
@AllArgsConstructor
public enum FileObjTypeEnum {

    /**
     * 附件上传类型 会以此名称作为文件目录
     */
    BANK_QR_CODE(1, "BANK_QR_CODE", "银行二维码", false),
    BANK_ACCOUNT_CONFIRM(2, "BANK_ACCOUNT_CONFIRM", "账户确认书", false),

    /**
     * 供货商上传文件枚举类型
     */
    SUPPLIER_ATTACHMENT(3, "SUPPLIER_ATTACHMENT", "供应商附件", false),
    SUPPLIER_CERTIFICATION(4, "SUPPLIER_CERTIFICATION", "供应商资质", false),
    /**
     * 承运商上传文件类型
     */
    CARRIER_CERTIFICATION(5, "CARRIER_CERTIFICATION", "承运商资质", false),
    DEALINGS_CERTIFICATION(6, "DEALINGS_CERTIFICATION", "服务商资质", false),
    BANK_ACCOUNT_BUSINESS_LICENSE(7, "BANK_ACCOUNT_BUSINESS_LICENSE", "营业执照", false),
    PRODUCT_PIC(8, "PRODUCT_PIC", "产品图库", true),
    RELEVANT_FILE(9, "RELEVANT_FILE", "产品关联文件", true),

    MAIN_INDUSTRY(10, "MAIN_INDUSTRY", "主营行业", false),
    PURCHASE_INQUIRY_ORDER(11, "PURCHASE_INQUIRY_ORDER", "采购询价单", false),
    // 出口订单
    DOMESTIC_ORDER(12, "DOMESTIC_ORDER", "内销订单", false),

    EXPORT_ORDER(13, "EXPORT_ORDER", "出口订单", false),
    /**
     * 销售报价单
     */
    QUOTATION_ORDER(14, "QUOTATION_ORDER", "销售报价单", false),
    /**
     * 采购订单附件
     */
    PURCHASE_ORDER(15, "PURCHASE_ORDER", "采购订单", false),
    /**
     * 供货商跟进记录附件
     */
    SUPPLIER_FOLLOW_UP_ATTACHMENT(16, "SUPPLIER_FOLLOW_UP_ATTACHMENT", "供货商跟进记录附件", false),
    /**
     * 承运商跟进记录附件
     */
    CARRIER_FOLLOW_UP_ATTACHMENT(17, "CARRIER_FOLLOW_UP_ATTACHMENT", "承运商跟进记录附件", false),
    /**
     * 服务商跟进记录附件
     */
    DEALINGS_FOLLOW_UP_ATTACHMENT(18, "DEALINGS_FOLLOW_UP_ATTACHMENT", "服务商跟进记录附件", false),
    /**
     * 生产任务单附件
     */
    PRODUCTION_FOLLOW_UP_ATTACHMENT(19, "PRODUCTION_FOLLOW_UP_ATTACHMENT", "生产任务单附件", false),
    /**
     * 付款单水单附件
     */
    PAYMENT_BILL_BANK_RECEIPT(20, "PAYMENT_BILL_BANK_RECEIPT", "付款单水单附件", false),
    /**
     * 人力资源-员工档案-员工照片
     */
    EMPLOYEE_PHOTO(21, "EMPLOYEE_PHOTO", "员工档案-员工照片", false),
    PRODUCT_IMAGE(22, "PRODUCT_IMAGE", "产品档案关联的图片信息", false),
    SALE_INQUIRY_ORDER(23, "INQUIRY_ORDER", "销售询价单", false),
    EDM_TEMPLATE_ATTACHMENT(24, "EDM_TEMPLATE_ATTACHMENT", "edm模板图片", false),
    EDM_SIGNATURE_ATTACHMENT(25, "EDM_SIGNATURE_ATTACHMENT", "edm签名图片", false),
    EDM_CONTENT_ATTACHMENT(26, "EDM_CONTENT_ATTACHMENT", "edm正文图片", false),

    CONTRACT_ADMINISTRATIVE(27, "CONTRACT_ADMINISTRATIVE", "行政合同", false),
    CONTRACT_BUSINESS(28, "CONTRACT_BUSINESS", "业务合同", false),
    CONTRACT_COMMERCIAL(29, "CONTRACT_COMMERCIAL", "商务合同", false),

    TENANT_BUSINESS_LICENSE(30, "TENANT_BUSINESS_LICENSE", "租户营业执照", false),
    TENANT_POWER_OFATTORNEY(31, "TENANT_POWER_OFATTORNEY", "授权委托书", false),

    MAIL_SIGN_ATTACHMENT(40, "MAIL_SIGN_ATTACHMENT", "邮件签名图片", false),
    MAIL_TEMPLATE_ATTACHMENT(41, "MAIL_TEMPLATE_ATTACHMENT", "邮件模板图片", false),

    OTHER_RECEIPT_ORDER(56, "OTHER_RECEIPT_ORDER", "其他收款单", false),
    PRODUCT_SKU_FILE(57, "PRODUCT_SKU_FILE", "产品SKU关联文件", false),
    WMS_SETTLEMENT_ORDER(58, "WMS_SETTLEMENT_ORDER", "物流结算单", false),


    GIFT_ORDER(62, "GIFT_ORDER", "赠品订单", false),

    MAIL_CONTENT_ATTACHMENT(98, "MAIL_CONTENT_ATTACHMENT", "邮件正文附件", false),
    MAIL_ATTACHMENT(99, "MAIL_ATTACHMENT", "邮件附件", false),
    CONTRACTUAL_OFFICIAL_SEAL(100, "CONTRACTUAL_OFFICIAL_SEAL", "合同专用章", false),
    OFFICIAL_SEAL(101, "OFFICIAL_SEAL", "公章", false),
    LOGO(102, "LOGO", "组织logo", false),
    WSM_ENTRY(103, "WSM_ENTRY", "入库单附件", false),
    WSM_IN_INSPECTION(104, "WSM_IN_INSPECTION", "入库检验单附件", false),

    WSM_OUT_INSPECTION(105, "WSM_OUT_INSPECTION", "出库检验单附件", false),
    WSM_PACKING(108, "WSM_PACKING", "拣配包装单", false),
    WMS_INVOICE(109, "WMS_INVOICE", "出运计划单附件", false),
    CRM_CONTACT_RECORD(110, "CRM_CONTACT_RECORD", "客户联系记录", false),
    COLLECTION_CLAIM_BANK_RECEIPT(111, "COLLECTION_CLAIM_BANK_RECEIPT", "收款认领单水单附件", false),
    CHAT_MESSAGE_FILE(112, "CHAT_MESSAGE_FILE", "聊天附件", false),
    SALE_RETURN_ORDER(121, "SALE_RETURN_ORDER", "销售退货单附件", false),
    PURCHASE_RETURN_ORDER(122, "PURCHASE_RETURN_ORDER", "采购退货单附件", false),
    PRODUCTION_RETURN_ORDER(123, "PRODUCTION_RETURN_ORDER", "生产退货单附件", false),
    USER_ELECTRONIC_SIGNATURE(124, "USER_ELECTRONIC_SIGNATURE", "用户-电子签章", false),
    COLLABORATIVE_OFFICE_DOCUMENTS(125, "COLLABORATIVE_OFFICE_MY_DOCUMENTS", "协同办公-我的文档", true),
    ORIGINAL_OUTPUT_INVOICE(126, "ORIGINAL_OUTPUT_INVOICE", "销项发票-发票原件", false),
    ORIGINAL_INPUT_INVOICE(127, "ORIGINAL_INPUT_INVOICE", "进项发票-发票原件", false),
    BRAND_LOGO(128, "BRAND_LOGO", "品牌logo", false),
    USER_AVATAR(129, "USER_AVATAR", "用户头像", false),
    HEADER_LOGO(130, "HEADER_LOGO", "页眉logo", false),
    LOGIN_BACKGROUND(131, "LOGIN_BACKGROUND", "首页背景图", false),
    CRM_CUSTOMER_ATTACHMENT(132, "CRM_CUSTOMER_ATTACHMENT", "客户往来附件", false),
    PUBLIC_DOCUMENTS(133, "PUBLIC_DOCUMENTS", "协同办公-公共文档", true),
    BORROW_MONEY_BILL(134, "BORROW_MONEY_BILL", "借款单附件", false),
    REPAYMENT_BILL(135, "REPAYMENT_BILL", "还款单附件", false),
    EXPENSE_APPLY(136, "EXPENSE_APPLY", "费用报销单", false),
    TRAVEL_EXPENSE_APPLY(137, "TRAVEL_EXPENSE_APPLY", "差旅报销单", false),
    PD_HANDBOOK(138, "PD_HANDBOOK", "产品手册", true),
    PRINT_TEMPLATE(139, "PRINT_TEMPLATE", "打印模板", true),
    PLAN_MANAGE(140, "PLAN_MANAGE", "计划管理附件信息", false),
    CONFERENCE_FILE(141, "CONFERENCE_FILE", "会议附件", false),
    TASK_MANAGE(142, "TASK_MANAGE", "任务管理附件信息", false),
    CRM_CONTACT_RECORD_MAIN_BODY(143, "CRM_CONTACT_RECORD_MAIN_BODY", "客户联系记录正文附件", false),
    SUPPLIER_CONTACT_RECORD_MAIN_BODY(144, "SUPPLIER_CONTACT_RECORD_MAIN_BODY", "供应商联系记录正文附件", false),
    CARRIER_CONTACT_RECORD_MAIN_BODY(145, "CARRIER_CONTACT_RECORD_MAIN_BODY", "承运商联系记录正文附件", false),
    DEALINGS_CONTACT_RECORD_MAIN_BODY(146, "DEALINGS_CONTACT_RECORD_MAIN_BODY", "服务商联系记录正文附件", false),
    PLAN_MANAGE_CONTENT(147, "PLAN_MANAGE_CONTENT", "计划管理正文附件信息", false),
    TASK_MANAGE_CONTENT(148, "TASK_MANAGE_CONTENT", "任务管理正文附件信息", false),
    CONFERENCE_FILE_CONTENT(149, "CONFERENCE_FILE_CONTENT", "会议正文附件", false),
    CONFERENCE_SUMMARY_FILE(150, "CONFERENCE_SUMMARY_FILE", "会议纪要附件", false),
    CONFERENCE_SUMMARY_CONTENT_FILE(151, "CONFERENCE_SUMMARY_CONTENT_FILE", "会议纪要正文附件", false),
    CONFERENCE_RESOLUTION_FILE(152, "CONFERENCE_RESOLUTION_FILE", "会议决议附件", false),
    CONFERENCE_RESOLUTION_CONTENT_FILE(153, "CONFERENCE_RESOLUTION_CONTENT_FILE", "会议决议正文附件", false),
    CONFERENCE_REVIEW_FILE(154, "CONFERENCE_REVIEW_FILE", "会议复盘附件", false),
    CONFERENCE_REVIEW_CONTENT_FILE(155, "CONFERENCE_REVIEW_CONTENT_FILE", "会议复盘正文附件", false),
    IMPORT_ERROR_LOG(156, "IMPORT_ERROR_LOG", "导入数据错误日志", false),
    MANAGER_AVATAR(157, "MANAGER_AVATAR", "管理端员工头像", false),
    MANAGER_COVER(158, "MANAGER_COVER", "管理端-内容管理封面图片", false),
    PRODUCT_SKU_IMAGE(159, "PRODUCT_SKU_IMAGE", "sku产品档案关联的图片信息", false),
    EDIT_RECORD(160, "EDIT_RECORD", "修改记录", false),
    PAYMENT_APPLY_BILL_FILE(161, "PAYMENT_APPLY_BILL_FILE", "付款申请单附件", false),
    PAYMENT_BILL_FILE(162, "PAYMENT_BILL_FILE", "付款单附件", false),
    PAYMENT_RELATION_BILL_FILE(163, "PAYMENT_RELATION_BILL_FILE", "付款单关联单据附件", false),
    RESUME_MANAGE(164, "RESUME_MANAGE", "简历管理简历附件", false),
    RECRUIT_PLAN(165, "RECRUIT_PLAN", "招聘计划富文本图片", false),
    ENQUIRY_IMAGE(166, "ENQUIRY_IMAGE", "询盘管理富文本图片", false),
    PERF_REVIEW_IMAGE(167, "PERF_REVIEW_IMAGE", "绩效复审富文本图片", false),
    TASK_TEMPLATE_IMAGE(168, "PERF_REVIEW_IMAGE", "任务模板富文本图片", false),
    DECLARATION_DOCUMENTS(169, "DECLARATION_DOCUMENTS", "报关单证", false),
    RECRUIT_OFFER_TEMPLATE(170, "RECRUIT_OFFER_TEMPLATE", "recruitOffer模板图片", false),
    RECRUIT_OFFER_LETTER(171, "RECRUIT_OFFER_LETTER", "录取通知富文本图片", false),
    CLUE_IMAGE(172, "CLUE_IMAGE", "线索管理富文本图片", false),
    FINANCE_SEAL(173, "FINANCE_SEAL", "财务专用章", false),
    PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE(174, "PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE", "采购询价单未建档产品上传图片", false),
    SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE(175, "SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE", "销售询价单未建档产品上传图片", false),
    OUTSOURCING_ORDER(176, "OUTSOURCING_ORDER", "委外订单", false),
    FACTORY_INVOICE_SHEET(177, "FACTORY_INVOICE_SHEET", "工厂发货单", false),
    INQ_SALE_ATTACHMENT(178, "INQ_SALE_ATTACHMENT", "销售询价附件", false),
    INQ_SALE_PD_IMG(179, "INQ_SALE_PD_IMG", "销售询价产品图片", false),
    INQ_SALE_PD_CUSTOMER_IMG(180, "INQ_SALE_PD_CUSTOMER_IMG", "销售询价客户图片", false),
    PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT(181, "PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT", "采购询价单产品报价SKU附件", false),

    CUSTOM_SEAL_1(182, "CUSTOM_SEAL_1", "自定义章一", false),
    CUSTOM_SEAL_2(183, "CUSTOM_SEAL_2", "自定义章二", false),
    CUSTOM_SEAL_3(184, "CUSTOM_SEAL_3", "自定义章三", false),
    PURCHASE_CHANGE_ORDER(185, "PURCHASE_CHANGE_ORDER", "采购变更单", false),
    TRAVEL_EXPENSE_APPLY_INVOICE(300, "TRAVEL_EXPENSE_APPLY_INVOICE", "差旅报销单费用明细发票附件", false),
    TRAVEL_EXPENSE_APPLY_BANK_RECEIPT(301, "TRAVEL_EXPENSE_APPLY_BANK_RECEIPT", "差旅报销单费用明细水单附件", false),
    TRAVEL_EXPENSE_APPLY_OTHER(302, "TRAVEL_EXPENSE_APPLY_OTHER", "差旅报销单费用明细其他附件", false),

    WHATSAPP_MESSAGE(10000, "WHATSAPP_MESSAGE", "WhatsApp消息附件", false),
    WHATSAPP_AVATAR(10001, "WHATSAPP_AVATAR", "WhatsApp头像", false),

    UMAIL_TEMPLATE_COVER(186, "UMAIL_TEMPLATE_COVER", "UMail模板列表缩略图", false),
    UMAIL_TEMPLATE_CONTENT(187, "UMAIL_TEMPLATE_CONTENT", "UMail模板正文文件", false),
    UMAIL_CAMPAIGN_TPL_CONTENT(188, "UMAIL_CAMPAIGN_TPL_CONTENT", "营销活动模板正文图片", false),

    EMPLOYEE_EDUCATION_DIPLOMA(189, "EMPLOYEE_EDUCATION_DIPLOMA", "员工档案-教育背景-学位证书附件", false),
    EMPLOYEE_EDUCATION_ACADEMIC_CERTIFICATE(190, "EMPLOYEE_EDUCATION_ACADEMIC_CERTIFICATE", "员工档案-教育背景-学历证书附件", false),
    EMPLOYEE_CERTIFICATE(191, "EMPLOYEE_EDUCATION_CERTIFICATE", "员工档案-资格证书附件", false),
    EMPLOYEE_CONTRACT(192, "EMPLOYEE_EDUCATION_CONTRACT", "员工档案-合同信息附件", false),
    EMPLOYEE_PERSONAL_DATA(193, "EMPLOYEE_PERSONAL_DATA", "员工档案-个人资料附件", false),
    CROSS_BORDER_ORDER(194, "CROSS_BORDER_ORDER", "跨境订单", false),
    ONLINE_ORDER(195, "ONLINE_ORDER", "在线订单", false),
    ECOMMERCE_OUTBOUND_SHEET(196, "ECOMMERCE_OUTBOUND_SHEET", "电商出库单", false),

    EMPLOYEE_REGULAR_APPLY(197, "EMPLOYEE_REGULAR_APPLY", "员工关系-转正申请附件", false),
    EMPLOYEE_TRANSFER_APPLY(198, "EMPLOYEE_TRANSFER_APPLY", "员工关系-调动申请附件", false),
    EMPLOYEE_LEAVE_APPLY(199, "EMPLOYEE_LEAVE_APPLY", "员工关系-离职申请附件", false),
    EMPLOYEE_ONBOARD_APPLY(200, "EMPLOYEE_ONBOARD_APPLY", "员工关系-入职申请附件", false),
    INVOICE_STUB(201, "INVOICE_STUB", "发票存根", false),
    // 职级评估附件
    RANK_APPLICATION(210, "RANK_APPLICATION", "职级申请附件", false),
    RANK_EVALUATION(211, "RANK_EVALUATION", "职级评估附件", false),
    MARKETING_EXHIBITION_VISIT_CARD(202, "MARKETING_EXHIBITION_VISIT_CARD", "展会拜访记录名片", false),
    MARKETING_EXHIBITION_VISIT_SCENE_PHOTO(203, "MARKETING_EXHIBITION_VISIT_SCENE_PHOTO", "展会拜访记录现场照片", false),
    // 资产管理
    ASSET_IMAGE(204, "ASSET_IMAGE", "资产图片", false),
    ASSET_PURCHASE_CONTRACT(205, "ASSET_PURCHASE_CONTRACT", "资产采购合同", false),
    ASSET_ENTRY_FILE(206, "ASSET_ENTRY_FILE", "资产入库单附件", false),
    ASSET_INFO_CONTRACT(207, "ASSET_INFO_CONTRACT", "资产档案采购合同", false),
    ASSET_DISPOSE_FILE(208, "ASSET_DISPOSE_FILE", "资产处置单附件", false),

    HR_ATT_IMPORT_SOURCE(212, "HR_ATT_IMPORT_SOURCE", "行政考勤导入源文件", false),
    HR_ATT_IMPORT_REPORT(213, "HR_ATT_IMPORT_REPORT", "行政考勤导入问题报告", false),
    HR_ATT_SIGN_IN_PHOTO(214, "HR_ATT_SIGN_IN_PHOTO", "行政考勤-工作签到-签到照片", false),
    HR_ATT_SIGN_OUT_PHOTO(215, "HR_ATT_SIGN_OUT_PHOTO", "行政考勤-工作签到-签退照片", false),
    HR_ATT_SIGN_IN_FOLLOW_UP_PHOTO(216, "HR_ATT_SIGN_IN_FOLLOW_UP_PHOTO", "行政考勤-工作签到-跟进照片", false),
    HR_ATT_PUNCH_PHOTO(217, "HR_ATT_PUNCH_PHOTO", "行政考勤-打卡现场照片", false),
    HR_ATT_LEAVE_APPLY(218, "HR_ATT_LEAVE_APPLY", "行政考勤-请假申请附件", false),
    HR_ATT_OUT_APPLY(219, "HR_ATT_OUT_APPLY", "行政考勤-外出申请附件", false),
    HR_ATT_TRAVEL_APPLY(220, "HR_ATT_TRAVEL_APPLY", "行政考勤-出差申请附件", false),
    HR_ATT_OVERTIME_APPLY(221, "HR_ATT_OVERTIME_APPLY", "行政考勤-加班申请附件", false),
    HR_ATT_PATCH_APPLY(222, "HR_ATT_PATCH_APPLY", "行政考勤-补卡申请附件", false),

    HR_ATT_CONFIRM_CERT_SIGNATURE(224, "HR_ATT_CONFIRM_CERT_SIGNATURE", "行政考勤-确认凭证历史签名", false),

    // AI 云记录音（私有读，只能用限时签名地址播放）
    FLASH_NOTE(225, "FLASH_NOTE", "AI 云记录音", false),

    // 通知公告附件
    ANNOUNCEMENT(303, "ANNOUNCEMENT", "通知公告附件", false),
    ANNOUNCEMENT_CONTENT(304, "ANNOUNCEMENT_CONTENT", "通知公告正文图片", false),
    // 面谈任务附件类型与前端保持一致。
    HR_TALK_FILE(223, "HR_TALK_FILE", "面谈任务附件", false),
    GOODS_CUSTOMS_ORIGINAL(228, "GOODS_CUSTOMS_ORIGINAL", "货物报关单单证原件", false),
    GOODS_CUSTOMS_IMPORT_FILE(229, "GOODS_CUSTOMS_IMPORT_FILE", "货物报关单导入源文件", false),
    TAX_REFUND_DECLARATION_IMPORT_FILE(230, "TAX_REFUND_DECLARATION_IMPORT_FILE", "退税申报表导入源文件", false),
    TAX_REFUND_FILING_MANUAL_FILE(233, "TAX_REFUND_FILING_MANUAL_FILE", "退税备案库手动上传附件", false),
    // 工作报告中心
    WORK_REPORT_PRIMARY(305, "WORK_REPORT_PRIMARY", "工作报告中心-主文件", false),
    WORK_REPORT_ATTACHMENT(306, "WORK_REPORT_ATTACHMENT", "工作报告中心-附加附件", false),
    WORK_REPORT_TEMPLATE_RICH_TEXT(307, "WORK_REPORT_TEMPLATE_RICH_TEXT", "工作报告中心-模板富文本图片", false),
    WORK_REPORT_TEMPLATE_IMAGE(308, "WORK_REPORT_TEMPLATE_IMAGE", "工作报告中心-模板图片字段附件", false),
    WORK_REPORT_RELATED_ATTACHMENT(309, "WORK_REPORT_RELATED_ATTACHMENT", "工作报告中心-关联项附件", false),
    WORK_REPORT_PROJECT_PRIMARY(310, "WORK_REPORT_PROJECT_PRIMARY", "工作报告中心-项目方案主文件", false),
    WORK_REPORT_PROJECT_ATTACHMENT(311, "WORK_REPORT_PROJECT_ATTACHMENT", "工作报告中心-项目方案附件", false);


    private static final List<FileObjTypeEnum> PRIVATE_TYPES = List.of(FLASH_NOTE);
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(FileObjTypeEnum.values()).map(FileObjTypeEnum::getObjType).toList();
    private static final Map<Integer, FileObjTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FileObjTypeEnum::getObjType, Function.identity()));

    private final Integer objType;

    private final String objDir;

    private final String objLabel;

    /**
     * 是否可重命名 部分业务业务名称和附件名称不同，可以重命名
     */
    private final Boolean canRename;


    /**
     * FileObjTypeEnum
     *
     * @return #{@link FileObjTypeEnum}
     */
    public static FileObjTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 检查枚举合法性
     *
     * @param objType 附件上传类型
     * @return true or false
     */
    public static Boolean containKey(Integer objType) {
        return STATUS_ENUM_VALUE_LIST.contains(objType);
    }

    /**
     * 获取枚举
     *
     * @param objType 值
     * @return 枚举
     */
    public static FileObjTypeEnum getByObjType(Integer objType) {
        return KEY_MAP.get(objType);
    }

    /**
     * 是否私有读业务：文件只由所属业务模块经服务端登记（ServerFileService），只能用限时签名地址访问，
     * 通用上传、下载、关联接口一律不处理（见《文件存储标准》）。
     *
     * @param objType 附件上传类型
     * @return 是否
     */
    public static boolean isPrivate(Integer objType) {
        return PRIVATE_TYPES.stream().anyMatch(type -> type.objType.equals(objType));
    }

    /**
     * 私有读业务的目录（正式文件路径里的 {业务目录} 段）。
     *
     * @return 目录
     */
    public static List<String> privateDirs() {
        return PRIVATE_TYPES.stream().map(FileObjTypeEnum::getObjDir).toList();
    }

    /**
     * 正式文件路径是否落在私有读业务的目录里。
     *
     * @param key OSS key
     * @return 是否
     */
    public static boolean inPrivateDir(String key) {
        return key != null && privateDirs().stream().anyMatch(dir -> key.contains("/" + dir + "/"));
    }

}
