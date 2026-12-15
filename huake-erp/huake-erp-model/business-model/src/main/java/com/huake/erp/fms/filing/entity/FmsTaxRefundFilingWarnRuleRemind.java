package com.huake.erp.fms.filing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 预警规则触达对象关联表（规则表 1:N）。
 * 一行 = 规则 × 触达类型 × 一个触达对象,四类并存（WarnRemindTypeEnum：1指定人员、2指定岗位、
 * 3指定部门、4指定角色）;名称不落库,回显/发送时按类型实时解析
 * （人员→sys_user、岗位/部门/角色→对应主数据,发送时岗位/部门/角色实时展开为用户列表）。
 *
 * <p>写入:warnRuleSave 保存规则时按"删旧插新"整批重建该规则的对象集合(uk_rule_type_remind 防重);
 * 读取:warnRuleDetail/定时任务按 rule_id(或 org_id)查出后按 remindType 分组。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-11
 */
@Getter
@Setter
@TableName("fms_tax_refund_filing_warn_rule_remind")
public class FmsTaxRefundFilingWarnRuleRemind extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID（冗余,便于按组织直查）")
    private Long orgId;

    @ApiModelProperty("预警规则主表ID（fms_tax_refund_filing_warn_rule.id）")
    private Long ruleId;

    @ApiModelProperty("触达对象类型：1指定人员、2指定岗位、3指定部门、4指定角色（WarnRemindTypeEnum）")
    private Integer remindType;

    @ApiModelProperty("触达对象ID（人员/岗位/部门/角色 的主键）")
    private Long remindId;
}
