package com.huake.erp.user.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 字典类型枚举
 *
 * @author heyangyang
 * @since 2022-12-05
 */
@Getter
@AllArgsConstructor
public enum DictDataEnum {

    /**
     * 用户性别
     */
    SYS_USER_SEX("用户性别", "sys_user_sex"),
    /**
     * 菜单状态
     */
    SYS_SHOW_HIDE("菜单状态", "sys_show_hide"),
    SYS_NORMAL_DISABLE("系统开关", "sys_normal_disable"),
    SYS_JOB_STATUS("任务状态", "sys_job_status"),
    SYS_JOB_GROUP("任务分组", "sys_job_group"),
    SYS_YES_NO("系统是否", "sys_yes_no"),
    SYS_NOTICE_TYPE("通知类型", "sys_notice_type"),
    SYS_NOTICE_STATUS("通知状态", "sys_notice_status"),
    SYS_OPER_TYPE("操作类型", "sys_oper_type"),
    SYS_COMMON_STATUS("系统状态", "sys_common_status"),
    SYS_ORDER_CLAUSE_TYPE("条款类型", "sys_order_clause_type"),
    CRM_CONSIGNEE_ADDRESS_TYPE("客户收件地址类型", "crm_consignee_address_type"),
    CRM_DEAL_STATUS("客户成交状态", "crm_deal_status"),
    CRM_TAX_TYPE("客户税务类型", "crm_tax_type"),
    CRM_TERMS_OF_PAYMENT("客户收款条件", "crm_terms_of_payment"),
    CRM_CUSTOMER_TYPE("客户客户类型", "crm_customer_type"),
    CRM_CUSTOMER_DATE_COLLECTION("客户日期收款月份选择", "crm_customer_date_collection"),
    SYS_COMPANY_TYPE("企业类型", "sys_company_type"),
    SYS_OPERATE_TYPE("经营类型", "sys_operate_type"),
    SYS_TAXPAYER_CERTIFICATION_TYPE("纳税人资质类型", "sys_taxpayer_certification"),
    SUPPLIER_TYPE("供货商类别", "supplier_type"),
    SYS_STAFF_SIZE("人员规模", "sys_staff_size"),
    SYS_ATTACHMENT_USE_GROUP("附件用途分组", "sys_attachment_use_group"),
    FOLLOW_UP_TYPE("跟进方式", "follow_up_type"),
    METERING_UNIT_TYPE("计量单位类别", "metering_unit_type"),
    JOB_STATUS("在职状态", "job_status"),
    PLAN_TYPE("计划类型", "plan_type"),
    PRIORITY_LEVEL("计划优先等级", "priority_level"),
    PLAN_STATE("计划状态", "plan_state"),
    PLAN_CATEGORY("计划类别", "plan_category"),
    TASK_TYPE("任务类型", "task_type"),
    TASK_PRIORITY_LEVEL("任务优先等级", "task_priority_level"),
    TASK_STATE("任务状态", "task_state"),
    TASK_CATEGORY("任务属性", "task_category"),
    TASK_CATEGORY_TYPE("任务类别", "task_category_type"),
    /**
     * 海关总署公共参数：监管方式（报关单 trade_mode，如 0110 一般贸易）
     */
    CUSTOMS_TRADE("监管方式", "customs_trade"),
    /**
     * 海关总署公共参数：计量单位（报关单 declaredUnit / firstUnit / secondUnit，如 千克）
     */
    CUSTOMS_UNIT("计量单位", "customs_unit"),
    /**
     * 海关总署公共参数：运输方式（货物报关单 transport_mode，如 2 水路运输）
     */
    CUSTOMS_TRANSPORT("运输方式", "customs_transport"),
    /**
     * 海关总署公共参数：征免方式（货物报关单商品行 levy_mode，如 1 照章征税）
     */
    CUSTOMS_LEVY_MODE("征免方式", "customs_levy_mode"),
    /**
     * 海关总署公共参数：成交方式（货物报关单 deal_mode / 电子报关单 trade_type，如 1 CIF）
     */
    CUSTOMS_DEAL_MODE("成交方式", "customs_deal_mode"),
    /**
     * 海关总署公共参数：包装种类（货物报关单 packaging_type，如 00 散装）
     */
    CUSTOMS_PACKAGING_TYPE("包装种类", "customs_packaging_type"),
    /**
     * 海关总署公共参数：征免性质（货物报关单 levy_type，如 101 一般征税）
     */
    CUSTOMS_LEVY_TYPE("征免性质", "customs_levy_type"),
    SYS_ES_CHANGE("ES切换", "sys_es_change");

    /**
     * 字典类型说明
     */
    private final String dictName;

    /**
     * 字典类型
     */
    private final String dictType;


}
