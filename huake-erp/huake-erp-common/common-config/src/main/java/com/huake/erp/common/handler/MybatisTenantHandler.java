package com.huake.erp.common.handler;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.google.common.collect.Sets;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.schema.Column;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * mybatis-plus多租户处理器
 *
 * @author xiaokang
 * @since 2022-12-08
 */

@Component
@Slf4j
public class MybatisTenantHandler implements TenantLineHandler {

    private static final Set<String> TABLE = Sets.newHashSet("crm_duplicate_group_item",
            "sys_dict_data",
            "sys_dict_type",
            "sys_menu",
            "sys_tenant",
            "sys_tenant_expansion",
            "sys_pv_menu",
            "sys_file",
            "sys_geographical_continent",
            "sys_geographical_country",
            "sys_geographical_state",
            "sys_geographical_city",
            "sys_geographical_time_zone",
            "bp_charge_user",
            "bp_category_correlation",
            "bp_supplier_industry",
            "pd_industry_category_relation",
            "edit_record",
            "biz_exchange_rate",
            "sys_rule_bill",
            "sys_param_item",
            "pcs_re_biz_event",
            "pcs_re_variable",
            "wms_packing_parcel_group_relation",
            "wms_packing_parcel",
            "biz_factory_invoice_parcel_group_relation",
            "biz_factory_invoice_packing_parcel",
            "wms_outbound_delivery_product_sku",
            "wms_outbound_delivery_parcel",
            "wms_outbound_delivery_parcel_group",
            "wms_outbound_delivery_parcel_group_relation",
            "region_temp",
            "m_base_data",
            "m_code_rule_bill",
            "m_code_rule_segment",
            "sys_base_data",
            "m_auxiliary",
            "message_template",
            "message_jump",
            "sys_rule_bill_module",
            "sys_rule_bill_field",
            "sys_rule_field_scheme",
            "sys_rule_field",
            "sys_print_template_data",
            "sys_print_template_data_column",
            "m_metering_unit",
            "m_mail_brand",
            "sys_build_in_role",
            "sys_build_in_role_menu",
            "biz_import_batch_record",
            "crm_user_customer_threshold",
            "pd_handbook_category",
            "m_print_template",
            "mail_address_verify_record",
            "mail_contacts",
            "wms_boxing_parcel_pd",
            "sys_repeated_limit",
            "co_conference_user_dept",
            "co_conference_appointment_time",
            "mail_send_trace",
            "edm_mail_send_trace",
            "biz_factory_invoice_parcel_group_relation",
            "edm_email_sending",
            "edm_email_campaign_recipient",
            "edm_email_campaign_customer",
            "perf_indicator_appraisal_label",
            "perf_indicator_appraisal_criteria",
            "perf_indicator_appraisal_object",
            "crm_open_pool_dept_relation",
            "m_perf_indicator_weight",
            "perf_scheme_content",
            "perf_scheme_exam_candidate",
            "perf_examination_rule_snapshot",
            "perf_evaluator_obvious",
            "perf_evaluator_obvious_rule",
            "perf_evaluator_transfer_record",
            "perf_evaluator_privileged_score",
            "perf_evaluator_transfer_user",
            "perf_evaluator_obvious_score",
            "sys_account",
            "recruit_plan_interviewer",
            "recruit_plan_job_info",
            "recruit_plan_related_comment",
            "perf_scheme_carbon_copy_recipient",
            "perf_review_meeting",
            "perf_scheme_evaluative_criteria",
            "perf_evaluator_obvious_comment",
            "wms_packing_product_sku",
            "sys_exchange_rate",
            "sys_product_attribute_unit",
            "xxl_job_info",
            "xxl_job_relation",
            "region_sub",
            "region_sub_self",
            "region_parent",
            "region_parent_self",
            "sys_schedule_execute_log",
            "recruit_interview_label_relation",
            "recruit_talent_label_relation",
            "wms_declaration_documents_parcel_group_relation",
            "pd_bom_product",
            "pd_bom_category_relation",
            "pd_bom_operation_record",
            "pd_bom_auxiliary",
            "outbox_message",
            "pd_bom_auxiliary",
            "biz_production_material",
            "pm_production_requisition_material",
            "pm_outsourcing_order_finance",
            "pm_outsourcing_order_logistics",
            "pm_outsourcing_order_material",
            "pm_outsourcing_order_payment",
            "pm_outsourcing_order_product",
            "pm_outsourcing_order_trade",
            "pm_production_requisition_material",
            "mail_server_availability",
            "pm_outsourcing_issue_material",
            "pm_outsourcing_packing_parcel",
            "pm_outsourcing_packing_parcel_group_relation",
            "pm_outsourcing_outbound_material",
            "pm_outsourcing_outbound_parcel",
            "pm_outsourcing_outbound_parcel_group",
            "pm_outsourcing_outbound_parcel_group_relation",
            "sys_product_attribute_param",
            "m_logistics_company_info",
            "archive_chat_relation",
            "sys_user_client",
            "message_template_lang",
            "message_info_lang",
            "archive_chat_relation",
            "tenant_chat_quota",
            "message_info_lang",
            "mail_read_status",
            "mail_recipients_suggest",
            "edm_umail_template_share",
            "edm_umail_customer_group_share",
            "edm_umail_template_build_in",
            "edm_umail_template_share",
            "mail_recipients_suggest",
            "s_sys_custom_form_catalog",
            "sys_contract_category_relation",
            "hr_param_item",
            "sys_calendar_holiday",
            "sys_rule_field_default_hiddle",
            "marketing_exhibition",
            "marketing_exhibition_option",
            "marketing_exhibition_option_rel",
            "marketing_exhibition_session",
            "marketing_exhibition_session_partner",
            "agent_api_token",
            "sys_service_order_item"
    );
    private static final Set<String> CHAT_TABLE = Sets.newHashSet("account",
            "message",
            "chat",
            "contact",
            "group_participant",
            "sys_user_client",
            "account_charge",
            "raw_message",
            "file",
            "file_related",
            "account_event_log");


    @Override
    public Expression getTenantId() {
        return new LongValue(SecurityUtil.getUser().getTenantId());
    }

    @Override
    public String getTenantIdColumn() {
        return TenantLineHandler.super.getTenantIdColumn();
    }

    /**
     * 需要忽略的表 单个sql忽略可以使用@InterceptorIgnore(tenantLine = "true")
     *
     * @param tableName 忽略表名
     * @return true or false
     */
    @Override
    public boolean ignoreTable(String tableName) {
        if (TenantIgnoreContext.isIgnored()) {
            return true;
        }
        if (tableName == null || tableName.isEmpty()) {
            return false;
        }
        // 该方法在每条 SQL 的每张表上都会被调用，只有带反引号时才做一次拷贝，
        // 避免高频路径上无谓的字符串创建
        String name = tableName.indexOf('`') >= 0 ? tableName.replace("`", "") : tableName;
        return TABLE.contains(name) || CHAT_TABLE.contains(name);
    }

    @Override
    public boolean ignoreInsert(List<Column> columns, String tenantIdColumn) {
        return TenantLineHandler.super.ignoreInsert(columns, tenantIdColumn);
    }

}
