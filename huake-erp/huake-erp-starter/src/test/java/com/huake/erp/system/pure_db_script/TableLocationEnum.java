package com.huake.erp.system.pure_db_script;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.assertj.core.util.Lists;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public enum TableLocationEnum {

    /**
     * 默认地址
     */
    TABLE_LOCATION_DEFAULT("D:\\exportScript\\other_script", Lists.newArrayList("")),
    /**
     * saas地址
     */
    TABLE_LOCATION_SAAS("D:\\exportScript\\saas_script", Lists.newArrayList(
            "m_edit_record", // 租户修改记录表
            "m_menu",
            "m_metering_unit", // 计量单位信息表
            "m_print_template",
            "m_role",
            "m_role_menu",
            "m_user",
            "m_user_role")),
    /**
     * 独立部署地址
     */
    TABLE_LOCATION_INDEPENDENT_DEPLOYMENT_("D:\\exportScript\\independent_deployment_script", Lists.newArrayList("m_auxiliary",
            "m_base_data",
            "m_mail_brand",
            "sys_area",
            "sys_auxiliary",
            "sys_bank_account",
            "sys_base_data",
            "sys_base_data_custom",
            "sys_batch_number_rule",
            "sys_brand",
            "sys_build_in_data_relate",
            "sys_build_in_role",
            "sys_build_in_role_menu",
            "sys_code_rule",
            "sys_code_rule_bill",
            "sys_code_rule_number",
            "sys_contact",
            "sys_dept",
            "sys_dict_data",
            "sys_dict_type",
            "sys_edit_record",
            "sys_enterprise",
            "sys_enterprise_addressee",
            "sys_file",
            "sys_file_extension",
            "sys_file_related",
            "sys_geographical_city",
            "sys_geographical_continent",
            "sys_geographical_country",
            "sys_geographical_state",
            "sys_geographical_time_zone",
            "sys_ip_home_white_list",
            "sys_log",
            "sys_login_log",
            "sys_menu",
            "sys_metering_unit",
            "sys_order_clause",
            "sys_organization",
            "sys_org_addressee",
            "sys_org_custom_field",
            "sys_org_custom_field_data",
            "sys_org_field",
            "sys_org_scheme_field",
            "sys_param_item",
            "sys_param_setting",
            "sys_post",
            "sys_print_template",
            "sys_print_template_data",
            "sys_print_template_data_column",
            "sys_product_attribute",
            "sys_product_name",
            "sys_pv_menu",
            "sys_reference_role",
            "sys_role",
            "sys_role_data_permission",
            "sys_role_data_permission_custom",
            "sys_role_edit_field",
            "sys_role_field",
            "sys_role_menu",
            "sys_role_relation",
            "sys_rule_bill",
            "sys_rule_bill_field",
            "sys_rule_bill_module",
            "sys_rule_field",
            "sys_rule_field_scheme",
            "sys_rule_field_width",
            "sys_schedule_execute",
            "sys_schedule_info",
            "sys_schedule_user",
            "sys_security_policy",
            "sys_tenant",
            "sys_tenant_expansion",
            "sys_tenant_plate_config",
            "sys_tenant_sale_after",
            "sys_user",
            "sys_user_config_column",
            "sys_user_dept",
            "sys_user_org",
            "sys_user_post",
            "sys_user_role",
            "sys_warehouse",
            "sys_warehouse_area",
            "sys_warehouse_position",
            "sys_warehouse_shelf")),
    /**
     * 存储过程地址
     */
    PROCEDURE("D:\\exportScript\\procedure", ProcedureEnum.TYPE_ENUM_VALUE_LIST);


    private final String location;

    private final List<String> tables;


    private static final Map<String, List<String>> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(TableLocationEnum::getLocation, TableLocationEnum::getTables));

    // 根据表明获取文件存储位置
    public static String getLocation(String tableName) {
        for (Map.Entry<String, List<String>> entry : KEY_MAP.entrySet()) {
            if (entry.getValue().contains(tableName)) {
                return entry.getKey();
            }
        }
        return TableLocationEnum.TABLE_LOCATION_DEFAULT.getLocation();
    }


}
