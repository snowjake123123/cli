package com.huake.erp.workbenches;

import cn.hutool.core.collection.CollUtil;

import java.util.List;

public class ToDoMenuConstants {

    /**
     * 待办事项前缀
     */
    public static final String TO_DO_PERMISSION_PREFIX = "work:todo:";

    /*=============================财务开始==============================*/
    /**
     * 待办事项-财务模块菜单id
     */
    public static final List<Long> FINANCE = CollUtil.toList(10L);
    /**
     * 待办事项-财务模块权限标志
     */
    public static final String TO_DO_FINANCE_PERMISSION = "work:todo:fms";
    /**
     * 待办事项-财务-待收款任务权限标志
     */
    public static final String TO_DO_RECEIVED_PERMISSION = "work:todo:fms:received:page";
    /**
     * 待办事项-财务-待开票权限标志
     */
    public static final String TO_DO_OUTPUT_INVOICE_PERMISSION = "work:todo:fms:output:invoice:page";
    /**
     * 待办事项-财务-待付款权限标志
     */
    public static final String TO_DO_PAYMENT_PERMISSION = "work:todo:fms:payment:bill";

    /**
     * 待办事项-财务-待收票权限标志
     */
    public static final String TO_DO_INVOICING_INCOME_PERMISSION = "work:todo:fms:invoicing:income:page";

    /**
     * 收款分页
     */
    public static final String RECEIVED_ALL_PERMISSION = "fms:received:page";
    /**
     * 开票分页
     */
    public static final String OUTPUT_INVOICE_ALL_PERMISSION = "fms:output:invoice:list";
    /**
     * 付款
     */
    public static final String PAYMENT_ALL_PERMISSION = "fms:payment:bill:list";

    /**
     * 收票
     */
    public static final String INVOICING_INCOME_ALL_PERMISSION = "fms:invoicing:income:page";

    /*=============================协同办公结束==============================*/

    /*=============================协同办公开始==============================*/
    /**
     * 待办事项-协同办公菜单id
     */
    public static final List<Long> COLLABORATIVE_OFFICE = CollUtil.toList(1L);
    /**
     * 待办事项-协同办公模块权限标志
     */
    public static final String TO_DO_COLLABORATIVE_OFFICE_PERMISSION = "work:todo:co";
    /**
     * 待办事项-协同办公-待参加会议权限标志
     */
    public static final String TO_DO_MEETING_PERMISSION = "work:todo:pending:meeting";
    /**
     * 待办事项-协同办公-待处理计划权限标志
     */
    public static final String TO_DO_PLAN_PERMISSION = "work:todo:pending:plan";
    /**
     * 待处理权限标志
     */
    public static final String TODO_PENDING = "work:todo:pending";

    /**
     * 全部任务分页
     */
    public static final String TASK_ALL_PERMISSION = "task:all:page";
    /**
     * 团队计划分页
     */
    public static final String PLAN_ALL_PERMISSION = "plan:group:page";
    /**
     * 会议预约
     */
    public static final String CONFERENCE_ALL_PERMISSION = "conference:reservation:page";

    /*=============================协同办公结束==============================*/

    /*=============================物流开始==============================*/
    /**
     * 待办事项-物流模块菜单id
     */
    public static final List<Long> LOGISTICS = CollUtil.toList(8L);
    /**
     * 待办事项-物流模块权限标志
     */
    public static final String TO_DO_LOGISTICS_PERMISSION = "work:todo:logistics";
    /**
     * 待办事项-待出运
     */
    public static final String TO_DO_INVOICE_PERMISSION = "work:todo:wms:invoice:list";
    /**
     * 待办事项-待结算
     */
    public static final String TO_DO_SETTLEMENT_PERMISSION = "work:todo:wms:settlement:list";
    /**
     * 待办事项-待制单
     */
    public static final String TO_DO_DECLARATION_PERMISSION = "work:todo:wms:express:manage:make:1";
    /**
     * 出运计划单分页
     */
    public static final String INVOICE_PERMISSION = "wms:invoice:list";
    /**
     * 物流结算单分页
     */
    public static final String SETTLEMENT_PERMISSION = "wms:settlement:list";
    /**
     * 报关单证分页
     */
    public static final String DECLARATION_PERMISSION = "wms:declaration:documents";
    /*=============================物流结束==============================*/



    /*=============================供应链开始==============================*/

    /**
     * 待办事项-供应链模块菜单id
     */
    public static final List<Long> SUPPLY = CollUtil.toList(112L);

    /**
     * 待办事项-供应链模块权限标志
     */
    public static final String TO_DO_SUPPLY_CHAIN_PERMISSION = "work:todo:supply_chain";
    /**
     * 待办事项-待供货计划
     */
    public static final String TO_DO_SUPPLY_PERMISSION = "work:todo:biz:supply:plan:list";

    /**
     * 待办事项-待采购
     */
    public static final String TO_DO_PURCHASE_PERMISSION = "work:todo:biz:purchase:order:list";
    /**
     * 待办事项-待生产
     */
    public static final String TO_DO_PRODUCTION_PERMISSION = "work:todo:biz:production:list";
    /**
     * 待办事项-供应链-待报价订单 指采购询价单
     */
    public static final String TODO_PURCHASE_INQUIRY_PERMISSION = "work:todo:inq:pur:inquiry:sheet";
    /**
     * 供货计划单分页
     */
    public static final String SUPPLY_PERMISSION = "biz:supply:plan:list";
    /**
     * 采购订单分页
     */
    public static final String PURCHASE_PERMISSION = "biz:purchase:order:list";
    /**
     * 生产任务单分页
     */
    public static final String PRODUCTION_PERMISSION = "biz:production:list";
    /**
     * 采购询价单分页
     */
    public static final String PURCHASE_INQUIRY_PERMISSION = "inq:pur:inquiry:list";

    /*=============================供应链结束==============================*/


    /*=============================仓储开始==============================*/

    /**
     * 待办事项-仓储模块菜单id
     */
    public static final List<Long> STORAGE = CollUtil.toList(9L);

    /**
     * 待办事项-仓储模块权限标志
     */
    public static final String TO_DO_WMS_PERMISSION = "work:todo:wms";

    /**
     * 待办事项-待入库
     */
    public static final String TO_DO_ENTRY_PERMISSION = "work:todo:wms:entry:page";
    /**
     * 待办事项-待出库
     */
    public static final String TO_DO_OUTBOUND_PERMISSION = "work:todo:wms:outbound:page";
    /**
     * 待办事项-待拣配
     */
    public static final String TO_DO_PACKING_PERMISSION = "work:todo:wms:packing:list";
    /**
     * 入库单分页
     */
    public static final String ENTRY_PERMISSION = "wms:entry:page";
    /**
     * 出库单分页
     */
    public static final String OUTBOUND_PERMISSION = "wms:outbound:page";
    /**
     * 拣配单分页
     */
    public static final String PACKING_PERMISSION = "wms:packing:list";

    /*=============================仓储结束==============================*/

    /*=============================质检开始==============================*/
    public static final List<Long> QUALITY = CollUtil.toList(112L);
    public static final String WMS_IN_INSPECTION_PAGE = "wms:in:inspection:page";
    public static final String TODO_WMS_IN_INSPECTION_PAGE = "work:todo:wms:in:inspection:page";
    public static final String WMS_OUT_INSPECTION_PAGE = "wms:out:inspection:page";
    public static final String TODO_WMS_OUT_INSPECTION_PAGE = "work:todo:wms:out:inspection:page";

    // 待处理邮件
    public static final String TODO_MAIL_PERMISSION = "work:todo:mail:account:overview";
    // 邮件管理
    public static final String MAIL_PERMISSION = "mail:account:overview";

    // 待处理询价
    public static final String TODO_QUALITY_INQUIRY_PERMISSION = "work:todo:biz:inquiry:list";
    public static final String QUALITY_INQUIRY_PERMISSION = "biz:inquiry:list";

    // 待处理售后
    public static final String TODO_AFTER_SALES_LIST = "work:todo:biz:after_sales:list";
    public static final String AFTER_SALES_LIST = "biz:after_sales:list";

    // 待评分绩效
    public static final String TODO_EVALUATION = "work:todo:hr:evaluation";
    public static final String EVALUATION = "hr:performance:evaluation";

    // 待复审绩效
    public static final String TODO_REVIEW = "work:todo:hr:review";
    public static final String REVIEW = "hr:performance:review";

    // 待面试管理
    public static final String TODO_INTERVIEW = "work:todo:hr:interview";
    public static final String INTERVIEW = "hr:recruit:interview";

    // 待审批
    public static final String TODO_APPROVAL = "work:todo:pending:approval";

    // 待处理任务

    /**
     * 待办事项-协同办公-待处理任务权限标志
     */
    public static final String TODO_TASK_PERMISSION = "work:todo:pending:task";

    // 售后
    public static final String TASK_PERMISSION = "task:my:page";

    /*=============================质检结束==============================*/

    /*=============================售后开始==============================*/
    public static final List<Long> AFTER_SALE = CollUtil.toList(74L);

    /*=============================售后结束==============================*/

    /*=============================销售开始==============================*/
    public static final List<Long> SALE = CollUtil.toList(5L, 7L);
    public static final String TODO_SALE = "work:todo:sale";
    public static final String TODO_CRM_FOLLOW_PERMISSION = "work:todo:crm:mine:follow";
    // 待询价订单
    public static final String TODO_SALE_INQUIRY_PERMISSION = "work:todo:crm:inquiry:list";
    // 待跟进报价 指销售报价单
    public static final String TODO_SALE_QUOTATION_PERMISSION = "work:todo:biz:quotation:list";
    public static final String CRM_FOLLOW_PAGE = "crm:private:follow";
    public static final String BIZ_INQUIRY_PAGE = "biz:inquiry:list";
    public static final String INQ_SALE_INQUIRY_PAGE = "inq:sale:inquiry:list";
    public static final String BIZ_QUOTATION_PAGE = "biz:quotation:list";


    /*=============================销售结束==============================*/
}
