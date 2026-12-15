package com.huake.erp.system.pure_db_script;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.assertj.core.util.Lists;

import java.util.List;

/**
 * 初始化数据
 *
 * @author heyangyang
 * @since 2023-12-18
 */
@Getter
@AllArgsConstructor
public enum TableInitEnum {
    /**
     * flyway 执行记录
     */
    FLYWAY_SCHEMA_HISTORY("flyway_schema_history", Lists.newArrayList(
            "select * from flyway_schema_history"
    )),
    /**
     * 辅助数据
     */
    M_AUXILIARY("m_auxiliary", Lists.newArrayList(
            "select * from m_auxiliary where delete_flag = 0"
    )),
    /**
     * 基础数据
     */
    M_BASE_DATA("m_base_data", Lists.newArrayList(
            "SELECT * from m_base_data"
    )),
    /**
     * 邮件品牌 新建组织初始化数据
     */
    M_MAIL_BRAND("m_mail_brand", Lists.newArrayList(
            "select * from m_mail_brand where delete_flag = 0"
    )),
    /**
     * /**
     * 菜单表
     */
    M_MENU("m_menu", Lists.newArrayList(
            "select * from m_menu where delete_flag = 0"
    )),
    /**
     * 计量单位
     */
    M_METERING_UNIT("m_metering_unit", Lists.newArrayList(
            "select * from m_metering_unit where delete_flag = 0"
    )),
    /**
     * 系统内置权重值信息表
     */
    M_PERF_INDICATOR_WEIGHT("m_perf_indicator_weight", Lists.newArrayList(
            "select * from m_perf_indicator_weight"
    )),
    /**
     * 内置打印模板 新建组织初始化数据
     */
    M_PRINT_TEMPLATE("m_print_template", Lists.newArrayList(
            "select * from m_print_template where delete_flag = 0"
    )),
    /**
     * 角色
     */
    M_ROLE("m_role", Lists.newArrayList(
            "select * from m_role where delete_flag = 0"
    )),
    /**
     * 角色和菜单关联表
     */
    M_ROLE_MENU("m_role_menu", Lists.newArrayList(
            "select * from m_role_menu"
    )),
    /**
     * 管理端用户
     */
    M_USER("m_user", Lists.newArrayList(
            "select * from m_user where is_admin = 1"
    )),
    /**
     * 用户的和角色关联表
     */
    M_USER_ROLE("m_user_role", Lists.newArrayList(
            "select * from m_user_role"
    )),
    /**
     * 消息模板
     */
    MESSAGE_TEMPLATE("message_template", Lists.newArrayList(
            "select * from message_template where delete_flag = 0"
    )),
    /**
     * 内置流程
     */
    pcs_re_model("pcs_re_model", Lists.newArrayList(
            "SELECT * FROM pcs_re_model where tenant_id = -1 and org_id = -1"
    )),
    /**
     * 流程定义-模型Bpmn
     */
    PCS_RE_MODEL_BPMN("pcs_re_model_bpmn", Lists.newArrayList(
            "SELECT bpmn.* FROM pcs_re_model_bpmn bpmn, pcs_re_model model WHERE bpmn.model_id = model.id AND model.tenant_id = - 1 AND model.org_id = - 1"
    )),
    /**
     * 内置部门信息表
     */
    SYS_BUILD_IN_DEPT("sys_build_in_dept", Lists.newArrayList(
            "SELECT * FROM sys_build_in_dept"
    )),
    /**
     * 内置岗位
     */
    SYS_BUILD_IN_POST("sys_build_in_post", Lists.newArrayList(
            "SELECT * FROM sys_build_in_post"
    )),
    /**
     * 内置岗位和部门关联表
     */
    SYS_BUILD_IN_POST_DEPT("sys_build_in_post_dept", Lists.newArrayList(
            "SELECT * FROM sys_build_in_post_dept"
    )),
    /**
     * 内置角色信息表
     */
    SYS_BUILD_IN_ROLE("sys_build_in_role", Lists.newArrayList(
            "select * from sys_build_in_role"
    )),
    /**
     * 内置角色和菜单关联表
     */
    SYS_BUILD_IN_ROLE_MENU("sys_build_in_role_menu", Lists.newArrayList(
            "select * from sys_build_in_role_menu"
    )),
    /**
     * 默认编码规则 新建组织初始化数据
     */
    M_CODE_RULE_BILL("m_code_rule_bill", Lists.newArrayList(
            "select * from m_code_rule_bill"
    )),
    /**
     * 默认编码规则 新建组织初始化数据
     */
    M_CODE_RULE_SEGMENT("m_code_rule_segment", Lists.newArrayList(
            "select * from m_code_rule_segment"
    )),
    /**
     * 字典值
     */
    SYS_DICT_DATA("sys_dict_data", Lists.newArrayList(
            "select * from sys_dict_data"
    )),
    /**
     * 字典类型表
     */
    SYS_DICT_TYPE("sys_dict_type", Lists.newArrayList(
            "select * from sys_dict_type"
    )),
    /**
     * 大陆表
     */
    SYS_GEOGRAPHICAL_CONTINENT("sys_geographical_continent", Lists.newArrayList(
            "select * from sys_geographical_continent"
    )),
    /**
     * 国家表
     */
    SYS_GEOGRAPHICAL_COUNTRY("sys_geographical_country", Lists.newArrayList(
            "select * from sys_geographical_country"
    )),
    /**
     * 省
     */
    SYS_GEOGRAPHICAL_STATE("sys_geographical_state", Lists.newArrayList(
            "select * from sys_geographical_state"
    )),
    /**
     * 城市
     */
    SYS_GEOGRAPHICAL_CITY("sys_geographical_city", Lists.newArrayList(
            "select * from sys_geographical_city"
    )),
    /**
     * 时区表
     */
    SYS_GEOGRAPHICAL_TIME_ZONE("sys_geographical_time_zone", Lists.newArrayList(
            "select * from sys_geographical_time_zone"
    )),
    /**
     * 菜单表
     */
    SYS_MENU("sys_menu", Lists.newArrayList(
            "select * from sys_menu where delete_flag = 0"
    )),
    /**
     * 系统参数配置项
     */
    SYS_PARAM_ITEM("sys_param_item", Lists.newArrayList(
            "SELECT * FROM sys_param_item"
    )),
    /**
     * 模板表
     */
    SYS_PRINT_TEMPLATE_DATA("sys_print_template_data", Lists.newArrayList(
            "select * from sys_print_template_data"
    )),
    /**
     * 打印模板-数据源字段
     */
    SYS_PRINT_TEMPLATE_DATA_COLUMN("sys_print_template_data_column", Lists.newArrayList(
            "select * from sys_print_template_data_column"
    )),
    /**
     * 菜单表
     */
    SYS_PV_MENU("sys_pv_menu", Lists.newArrayList(
            "select * from sys_pv_menu"
    )),
    /**
     * API防抖提交限制表
     */
    SYS_REPEATED_LIMIT("sys_repeated_limit", Lists.newArrayList(
            "select * from sys_repeated_limit"
    )),
    /**
     * 系统单据表
     */
    SYS_RULE_BILL("sys_rule_bill", Lists.newArrayList(
            "select * from sys_rule_bill"
    )),
    /**
     * 系统单据-模块表
     */
    SYS_RULE_BILL_MODULE("sys_rule_bill_module", Lists.newArrayList(
            "select * from sys_rule_bill_module"
    )),
    /**
     * 系统单据-字段配置表
     */
    SYS_RULE_BILL_FIELD("sys_rule_bill_field", Lists.newArrayList(
            "select * from sys_rule_bill_field"
    )),
    /**
     * 系统单据-模块表
     */
    SYS_RULE_FIELD("sys_rule_field", Lists.newArrayList(
            "select * from sys_rule_field"
    )),
    /**
     * 系统单据-字段管理表
     */
    SYS_RULE_FIELD_SCHEME("sys_rule_field_scheme", Lists.newArrayList(
            "select * from sys_rule_field_scheme"
    )),
    /**
     * 系统字段宽度默认配置
     */
    SYS_RULE_FIELD_WIDTH_DEFAULT("sys_rule_field_width_default", Lists.newArrayList(
            "select * from sys_rule_field_width_default"
    )),

    /**
     * 角色菜单数据权限关系表
     */
    SYS_ROLE_DATA_PERMISSION("sys_role_data_permission", Lists.newArrayList(
            "SELECT * FROM sys_role_data_permission where tenant_id is null"
    )),

    /**
     * 编码规则
     */
    sys_code_rule_bill("sys_code_rule_bill", Lists.newArrayList(
            "select * from sys_code_rule_bill where delete_flag = 0 and tenant_id = -1"
    )),

    /**
     * xxl-job
     */
    XXL_JOB_GROUP("xxl_job_group", Lists.newArrayList(
            "SELECT * FROM xxl_job_group"
    )),
    /**
     * xxl-job
     */
    XXL_JOB_INFO("xxl_job_info", Lists.newArrayList(
            "SELECT * FROM xxl_job_info"
    )),
    /**
     * xxl-job
     */
    XXL_JOB_LOCK("xxl_job_lock", Lists.newArrayList(
            "SELECT * FROM xxl_job_lock"
    )),
    /**
     * xxl-job
     */
    XXL_JOB_LOGGLUE("xxl_job_logglue", Lists.newArrayList(
            "SELECT * FROM xxl_job_logglue"
    )),
    /**
     * xxl-job
     */
    XXL_JOB_REGISTRY("xxl_job_registry", Lists.newArrayList(
            "SELECT * FROM xxl_job_registry"
    )),
    /**
     * xxl-job
     */
    XXL_JOB_USER("xxl_job_user", Lists.newArrayList(
            "SELECT * FROM xxl_job_user"
    )),
    /**
     * 邮件营销模板信息表
     */
    EDM_MAIL_TEMPLATE_BUILD_IN("edm_mail_template_build_in", Lists.newArrayList(
            "SELECT * FROM edm_mail_template_build_in"
    )),
    /**
     * 邮件营销模板标签
     */
    EDM_TAG_BUILD_IN("edm_tag_build_in", Lists.newArrayList(
            "SELECT * FROM edm_tag_build_in"
    )),
    /**
     * 邮件营销模板标签
     */
    VERSION_NUMBER("version_number", Lists.newArrayList(
            "SELECT * FROM version_number"
    ));

    /**
     * 表明
     */
    private final String tableName;

    /**
     * 表初始化数据
     */
    private final List<String> sqls;

    public static List<String> getEnum(String tableName) {
        for (TableInitEnum tableInitEnum : TableInitEnum.values()) {
            if (tableInitEnum.getTableName().equals(tableName)) {
                return tableInitEnum.sqls;
            }
        }
        return null;
    }

}
