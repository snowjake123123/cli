package com.huake.erp.model.base.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 单据类型
 *
 * @author xiaokang
 * @since 2023-04-04
 */
@Getter
@AllArgsConstructor
public enum BizSourceBillTypeEnum {

    MERGE(-1, "合并单据", "bill.minus_one"),
    NONE(0, "无源单", "bill.zero"),
    SALES_INQUIRY_SHEET(1, "销售询价单", "bill.one"),
    SALES_QUOTATION_SHEET(2, "销售报价单", "bill.two"),
    PURCHASE_ORDER(3, "采购订单", "bill.three"),
    IN_QUALITY_INSPECTION(4, "入库检验单", "bill.four"),
    PURCHASE_INQUIRY_SHEET(5, "采购询价单", "bill.five"),
    FACTORY_INVOICE_SHEET(6, "工厂发货单", "bill.six"),
    PRODUCTION_TASK_SHEET(7, "生产订单", "bill.seven"),
    OUTBOUND_INSPECTION_SHEET(8, "出库检验单", "bill.eight"),
    OUTBOUND_SHEET(9, "销售出库单", "bill.nine"),
    WAREHOUSING_REMINDER_SHEET(10, "入库提醒单", "bill.ten"),
    ENTRY_SHEET(11, "采购入库单", "bill.eleven"),
    DOMESTIC_ORDER(12, "内销订单", "bill.twelve"),
    EXPORT_ORDER(13, "出口订单", "bill.thirteen"),
    OTHER_ENTRY_ORDER(14, "其他入库单", "bill.fourteen"),
    OTHER_OUT_ORDER(15, "其他出库单", "bill.fifteen"),
    INVENTORY_CHECK_PLAN(16, "库存盘点计划单", "bill.sixteen"),
    INVENTORY_CHECK_SHEET(17, "库存盘点单", "bill.seventeen"),
    WMS_INVOICE_SHEET(18, "出运计划单", "bill.eighteen"),
    PACKING_SHEET(19, "拣配包装单", "bill.nineteen"),
    TRANSFER_OUT_ORDER(20, "库存调拨出库单", "bill.twenty"),
    TRANSFER_IN_ORDER(21, "库存调拨入库单", "bill.twenty_one"),
    INQ_SALE_INQUIRY(22, "销售询价单", "bill.twenty_two"),
    INQ_PUR_INQUIRY(23, "采购询价单", "bill.twenty_three"),
    WMS_SETTLEMENT(24, "物流结算单", "bill.twenty_four"),
    EXPRESS_SHIPPING(25, "快递运输单", "bill.twenty_five"),
    PAYMENT_APPLY_BILL(26, "付款申请单", "bill.twenty_six"),
    DECLARATION_DOCUMENTS(27, "报关单证", "bill.twenty_seven"),
    DECLARATION_ORDER(28, "报关单", "bill.twenty_eight"),
    COMMERCIAL_INVOICE(29, "商业发票", "bill.twenty_nine"),
    BOXING_ORDER(30, "装箱单", "bill.thirty"),
    DECLARATION_ENTRUST(31, "报关委托书", "bill.thirty_one"),
    DECLARATION_ELEMENTS(32, "申报要素", "bill.thirty_two"),
    PAYMENT_BILL(33, "付款单", "bill.thirty_three"),
    COLLECTION_CLAIM_FORM(34, "收款认领单", "bill.thirty_four"),
    FOREIGN_EXCHANGE_TO_BILL(35, "外汇到账单", "bill.thirty_five"),
    RECEIPT(36, "收款单", "bill.thirty_six"),
    SALE_RECONCILIATION(37, "业务对账报表", "bill.thirty_seven"),
    AFTER_SALES_ORDER(40, "售后服务单", "bill.forty"),
    SALES_RETURN_ORDER(41, "销售退货单", "bill.forty_one"),
    PURCHASE_RETURN_ORDER(42, "采购退货单", "bill.forty_two"),
    PRODUCTION_RETURN_ORDER(43, "生产退货单", "bill.forty_three"),
    EXPENSE_APPLY_ORDER(44, "费用报销单", "bill.forty_four"),
    TRAVEL_EXPENSE_APPLY_ORDER(45, "差旅报销单", "bill.forty_five"),
    BORROW_MONEY_BILL(46, "借款单", "bill.forty_six"),
    REPAYMENT_BILL(47, "还款单", "bill.forty_seven"),
    OUTPUT_INVOICE(49, "销项发票", "bill.forty_eight"),
    INPUT_INVOICE(50, "进项发票", "bill.fifty"),
    REFUND_APPLY_BILL(51, "退款申请单", "bill.fifty_one"),
    EMPLOYEE_FILE(52, "员工档案", "bill.fifty_two"),
    PRODUCT_ARCHIVES(53, "产品档案", "bill.fifty_three"),
    ORDER_CLAUSE(54, "订单条款", "bill.fifty_four"),
    INVOICING_APPLICATION(55, "开票申请单", "bill.fifty_five"),
    OTHER_PAYMENT_RECEIPT(56, "其他收款单", "bill.fifty_six"),
    OTHER_PAYMENT_DOCUMENT(57, "其他付款单", "bill.fifty_seven"),
    CUSTOMER(58, "客户档案", "bill.fifty_eight"),
    SUPPLIER(59, "供货商", "bill.fifty_nine"),
    SUPPLIER_CATE(591, "供货商分类", "bill.five_nine_one"),
    CARRIER(60, "承运商", "bill.sixty"),
    CARRIER_CATE(601, "承运商分类", "bill.six_zero_one"),
    CORRESPONDENT(61, "服务商", "bill.sixty_one"),
    CORRESPONDENT_CATE(611, "服务商分类", "bill.six_one_one"),
    GIVEAWAY_ORDER(62, "赠品订单", "bill.sixty_two"),
    MAIL(63, "邮件管理", "bill.sixty_three"),
    SCHEDULE_REMIND(64, "日程", "bill.sixty_four"),
    LOGIN_LOG(65, "登录日志", "bill.sixty_five"),
    PD_IMG_ALBUM(66, "产品图库", "bill.sixty_six"),
    ARRIVAL_NOTICE(67, "入库通知单", "bill.sixty_seven"),
    PD_HANDBOOK(68, "产品手册", "bill.sixty_eight"),
    INVENTORY(69, "库存余额", "bill.sixty_nine"),
    USER_REFRESH(70, "用户刷新", "bill.seventy"),
    CONFERENCE(71, "会议", "bill.seventy_one"),
    INVOICE_NOTIFICATION(72, "开票通知单", "bill.seventy_two"),
    PERF_SCHEME(73, "绩效方案", "bill.seventy_three"),
    PERF_REVIEW(74, "绩效复审", "bill.seventy_four"),
    PERF_EVALUATION(75, "绩效评估", "bill.seventy_five"),
    SUPPLY_PLAN(76, "供货计划单", "bill.seventy_six"),
    ENQUIRY(77, "询盘管理", "bill.seventy_seven"),
    RECRUIT_PLAN(78, "招聘计划", "bill.seventy_eight"),
    INTERVIEW_MANAGEMENT(80, "面试管理", "bill.eighty"),
    TASK(81, "任务", "bill.eighty_one"),
    CLUE(82, "线索管理", "bill.eighty_two"),
    TALENT_FILE_MANAGE(83, "人才管理", "bill.eighty_three"),
    OFFER_LETTER(84, "录取通知", "bill.eighty_four"),
    RECRUIT_RESUME_MANAGE(85, "简历管理", "bill.eighty_five"),
    TASK_TEMPLATE(86, "任务模板", "bill.eighty_six"),
    ORG_DEPT(90, "部门管理", "bill.ninety"),
    ORG_POST(91, "岗位管理", "bill.ninety_one"),
    ORG_USER(92, "用户管理", "bill.ninety_two"),
    ORG_ROLE(93, "角色管理", "bill.ninety_three"),
    ORG_WAREHOUSE(94, "仓库管理", "bill.ninety_four"),
    PUBLIC_DOCUMENT(95, "公共文档", "bill.ninety_five"),
    PUBLIC_DOCUMENT_CATEGORY(96, "公共文档分类", "bill.ninety_six"),
    PRODUCT_ATTRIBUTE(97, "产品属性", "bill.ninety_seven"),
    PRINT_TEMPLATE(98, "打印模板", "bill.ninety_eight"),
    METERING_UNIT(99, "计量单位", "bill.ninety_nine"),
    COLLABORATIVE_OFFICE_DOCUMENTS(100, "我的文档", "bill.one_hundred"),
    CONFERENCE_TEMPLATE(101, "会议模板", "bill.one_zero_one"),
    CONFERENCE_RESERVATION(102, "预约会议", "bill.one_zero_two"),
    MAIN_INDUSTRY(103, "主营行业", "bill.one_zero_three"),
    PLAN_MANAGE(104, "计划管理", "bill.one_zero_four"),
    ASSESSMENT_INDEX(105, "考核指标", "bill.one_zero_five"),
    BOM(106, "BOM清单", "bill.one_zero_six"),
    PRODUCT_CATEGORY(107, "产品分类", "bill.one_zero_seven"),
    PRODUCTION_ENTRY_SHEET(108, "生产入库单", "bill.one_zero_eight"),
    PRODUCTION_MATERIAL(109, "生产领料单", "bill.one_zero_nine"),
    PRODUCTION_RETURN_ENTRY_SHEET(110, "退料入库单", "bill.one_ten"),
    OUTSOURCING_ENTRY_SHEET(111, "委外入库单", "bill.one_one_one"),
    OUTSOURCING_ORDER(112, "委外订单", "bill.one_one_two"),
    OUTSOURCING_ISSUE(113, "委外发料单", "bill.one_one_three"),
    OUTSOURCING_OUTBOUND(114, "委外出库单", "bill.one_one_four"),
    OUTSOURCING_PACKING(115, "委外拣配单", "bill.one_one_five"),
    SALE_RETURN_ENTRY_SHEET(116, "退货入库单", "bill.one_one_six"),
    RETURN_OUTBOUND_DELIVERY(117, "退货出库单", "bill.one_one_seven"),
    WMS_INV_WARNING_RULE(118, "库存预警服务", "bill.one_one_eight"),
    EDM_UMAIL_CAMPAIGN(119, "邮件营销活动", "bill.one_one_nine"),
    CUSTOM_FORM_APPLY(120, "自定义表单申请单", "bill.one_two_zero"),
    PURCHASE_CHANGE_ORDER(130, "采购变更单", "bill.one_three_zero"),
    SALE_CHANGE_ORDER(131, "销售变更单", "bill.one_three_one"),
    EDM_UMAIL_TEMPLATE(132, "邮件营销模板", "bill.one_three_two"),
    EDM_UMAIL_DOMAIN(133, "邮件营销域名", "bill.one_three_three"),
    EDM_UMAIL_CUSTOMER_GROUP(134, "邮件营销客群", "bill.one_three_four"),
    CROSS_BORDER_ORDER(135, "跨境订单", "bill.one_three_five"),
    ONLINE_ORDER(136, "在线订单", "bill.one_three_six"),
    ECOMMERCE_OUTBOUND_SHEET(137, "电商出库单", "bill.one_three_seven"),
    CRM_FOLLOWUP_MIGRATE(140, "客户跟进记录迁移", "bill.one_four_zero"),
    SUPPLIER_FOLLOWUP_MIGRATE(141, "供货商跟进记录迁移", "bill.one_four_one"),
    CARRIER_FOLLOWUP_MIGRATE(142, "承运商跟进记录迁移", "bill.one_four_two"),
    CORRESPONDENT_FOLLOWUP_MIGRATE(143, "服务商跟进记录迁移", "bill.one_four_three"),
    EMPLOYEE_ONBOARD(146, "员工入职申请", "bill.one_four_six"),
    EMPLOYEE_REGULAR_APPLY(147, "员工转正申请", "bill.one_four_seven"),
    EMPLOYEE_TRANSFER(148, "员工调动申请", "bill.one_four_eight"),
    EMPLOYEE_LEAVE(149, "员工离职申请", "bill.one_four_nine"),

    CONTRACT_CATEGORY_ADMINISTRATIVE(150, "行政合同分类", "bill.one_five_zero"),
    CONTRACT_CATEGORY_BUSINESS(151, "业务合同分类", "bill.one_five_one"),
    CONTRACT_CATEGORY_COMMERCIAL(152, "商务合同分类", "bill.one_five_two"),

    CONTRACT_ADMINISTRATIVE(153, "行政合同", "bill.one_five_three"),
    CONTRACT_BUSINESS(154, "业务合同", "bill.one_five_four"),
    CONTRACT_COMMERCIAL(155, "商务合同", "bill.one_five_five"),
    CUSTOMS_DECLARATION(158, "电子报关单", "bill.one_five_eight"),
    TAX_REFUND_DECLARATION(159, "退税申报单", "bill.one_five_nine"),
    CUSTOMS_GOODS(160, "货物报关单", "bill.one_six_zero"),
    TAX_REFUND_FILING(161, "退税备案库", "bill.one_six_one"),
    POST_SEQ(162, "岗位序列", "bill.one_six_two"),
    GRADE_CHANNEL(163, "职级通道", "bill.one_six_three"),
    GRADE_LEVEL(164, "职级管理", "bill.one_six_four"),
    INVOICE_STUB(165, "发票存根", "bill.one_six_five"),
    AD_APPLY(192, "广告申请单", "bill.one_nine_two"),
    ATTENDANCE_LEAVE_APPLY(193, "请假申请", "bill.one_nine_three"),
    ATTENDANCE_OUT_APPLY(194, "外出申请", "bill.one_nine_four"),
    ATTENDANCE_TRAVEL_APPLY(195, "出差申请", "bill.one_nine_five"),
    ATTENDANCE_OVERTIME_APPLY(196, "加班申请", "bill.one_nine_six"),
    ATTENDANCE_PATCH_APPLY(197, "补卡申请", "bill.one_nine_seven"),
    ATTENDANCE_FIELD_PUNCH(191, "外勤打卡", "bill.one_nine_one"),
    ATTENDANCE_CONFIRM(199, "考勤确认", "bill.one_nine_nine"),
    HR_ATT_CONFIRM_CERT(200, "考勤确认凭证", "bill.two_zero_zero"),
    ATTENDANCE_LEAVE_CANCEL(201, "请假取消申请", "bill.two_zero_one"),
    ATTENDANCE_OUT_CANCEL(202, "外出取消申请", "bill.two_zero_two"),
    ATTENDANCE_TRAVEL_CANCEL(203, "出差取消申请", "bill.two_zero_three"),
    ATTENDANCE_OVERTIME_CANCEL(204, "加班取消申请", "bill.two_zero_four"),
    ATTENDANCE_PATCH_CANCEL(205, "补卡取消申请", "bill.two_zero_five"),
    ATTENDANCE_LEAVE_EDIT(206, "请假修改申请", "bill.two_zero_six"),
    ATTENDANCE_OUT_EDIT(207, "外出修改申请", "bill.two_zero_seven"),
    ATTENDANCE_TRAVEL_EDIT(208, "出差修改申请", "bill.two_zero_eight"),
    ATTENDANCE_OVERTIME_EDIT(209, "加班修改申请", "bill.two_zero_nine"),
    ATTENDANCE_PATCH_EDIT(210, "补卡修改申请", "bill.two_one_zero"),
    GENERAL_RANK_STANDARDS(166, "通用职级标准", "bill.one_six_six"),
    POSITION_RANK_STANDARDS(167, "岗位职级标准", "bill.one_six_seven"),
    RANK_FILES(168, "职级档案", "bill.one_six_eight"),
    RANK_APPLICATION(169, "职级申请", "bill.one_six_nine"),
    RANK_EVALUATION(170, "职级评估", "bill.one_seven_zero"),
    RANK_SETTINGS(171, "职级设置", "bill.one_seven_one"),
    MARKETING_EXHIBITION_PLAN(180, "参展计划", "bill.one_eight_zero"),
    MARKETING_EXHIBITION_VISIT(181, "拜访记录", "bill.one_eight_one"),
    CUSTOM_FORM(182, "表单设计", "bill.one_eight_two"),
    DING_MEMBER(185, "钉钉", "bill.one_eight_five"),
    SRV_SERVICE_ORDER(186, "服务订单", "bill.one_eight_six"),
    ANNOUNCEMENT(190, "通知公告", "bill.one_nine_zero"),
    // 面谈管理沿用来源分支的单据类型，保持前后端一致。
    HR_TALK(198, "面谈管理", "bill.one_nine_eight"),
    /**
     * 工作报告中心
     */
    WORK_REPORT(219, "工作报告", "bill.two_one_nine"),
    PROJECT_PLAN(220, "项目方案", "bill.two_two_zero"),
    ASSET_INFO(211, "资产档案", "bill.two_one_one"),
    ASSET_PURCHASE_ORDER(212, "资产采购单", "bill.two_one_two"),
    ASSET_ENTRY_ORDER(213, "资产入库单", "bill.two_one_three"),
    ASSET_CATEGORY(214, "资产分类", "bill.two_one_four"),
    ASSET_STANDARD(215, "标准规格物", "bill.two_one_five"),
    ASSET_RECEIVE_ORDER(216, "资产领用单", "bill.two_one_six"),
    ASSET_RETURN_ORDER(217, "资产归还单", "bill.two_one_seven"),
    ASSET_DISPOSE_ORDER(218, "资产处置单", "bill.two_one_eight");


    public static final Map<Integer, BizSourceBillTypeEnum> ENTRY_ENUM_MAP = Arrays.asList(
                    NONE,
                    ENTRY_SHEET,
                    SALE_RETURN_ENTRY_SHEET,
                    OTHER_ENTRY_ORDER,
                    TRANSFER_IN_ORDER,
                    PRODUCTION_RETURN_ENTRY_SHEET,
                    PRODUCTION_ENTRY_SHEET,
                    OUTSOURCING_ENTRY_SHEET).stream()
            .collect(Collectors.toMap(BizSourceBillTypeEnum::getValue, Function.identity()));
    public static final Map<Integer, BizSourceBillTypeEnum> ENTRY_ENUM_MAP_NOT_NONE = Arrays.asList(
                    ENTRY_SHEET,
                    SALE_RETURN_ENTRY_SHEET,
                    OTHER_ENTRY_ORDER,
                    TRANSFER_IN_ORDER,
                    PRODUCTION_RETURN_ENTRY_SHEET,
                    PRODUCTION_ENTRY_SHEET,
                    OUTSOURCING_ENTRY_SHEET).stream()
            .collect(Collectors.toMap(BizSourceBillTypeEnum::getValue, Function.identity()));
    public static final Map<Integer, BizSourceBillTypeEnum> FREEZE_ENUM_MAP = Arrays.asList(
                    EXPORT_ORDER,
                    DOMESTIC_ORDER,
                    CROSS_BORDER_ORDER,
                    ONLINE_ORDER,
                    PRODUCTION_TASK_SHEET,
                    OUTSOURCING_ORDER,
                    OTHER_OUT_ORDER,
                    TRANSFER_OUT_ORDER,
                    AFTER_SALES_ORDER,
                    PRODUCTION_RETURN_ORDER,
                    PURCHASE_RETURN_ORDER,
                    OUTSOURCING_ISSUE).stream()
            .collect(Collectors.toMap(BizSourceBillTypeEnum::getValue, Function.identity()));
    public static final Map<Integer, BizSourceBillTypeEnum> NOT_JUMP_ENUM_MAP = Arrays.asList(
                    CRM_FOLLOWUP_MIGRATE,
                    SUPPLIER_FOLLOWUP_MIGRATE,
                    CARRIER_FOLLOWUP_MIGRATE,
                    CORRESPONDENT_FOLLOWUP_MIGRATE,
                    ATTENDANCE_FIELD_PUNCH).stream()
            .collect(Collectors.toMap(BizSourceBillTypeEnum::getValue, Function.identity()));
    private static final Map<Integer, BizSourceBillTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizSourceBillTypeEnum::getValue, Function.identity()));
    private static final List<Integer> TYPE_ENUM_VALUE_LIST =
            Arrays.stream(BizSourceBillTypeEnum.values()).map(BizSourceBillTypeEnum::getValue).toList();
    /**
     * 值
     */
    private final Integer value;
    /**
     * 描述
     */
    private final String desc;
    /**
     * i18n key
     */
    private final String i18nKey;

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean checkValue(Integer value) {
        return TYPE_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        if (Boolean.FALSE.equals(checkValue(value))) {
            return null;
        }
        return KEY_MAP.get(value).getDesc();
    }

    /**
     * 根据名称获取key
     *
     * @param desc 描述
     * @return key
     */
    public static Integer getValueByDesc(String desc) {
        BizSourceBillTypeEnum en = Arrays.stream(BizSourceBillTypeEnum.values())
                .filter(e -> CharSequenceUtil.equals(e.getDesc(), desc))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(en)) {
            return 0;
        }
        return en.getValue();
    }

    /**
     * 获取枚举
     *
     * @param value 值
     * @return 枚举
     */
    public static BizSourceBillTypeEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    public static List<String> getDescListByValues(List<String> values) {
        return values.stream().map(Integer::valueOf).map(BizSourceBillTypeEnum::getDescByValue).toList();
    }
}
