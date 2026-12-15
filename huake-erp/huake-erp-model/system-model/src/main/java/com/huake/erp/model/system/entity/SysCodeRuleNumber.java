package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author jiangzc
 * @since 2022-11-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_code_rule_number")
@ApiModel(value = "CodeRuleNumber", description = "编码规则数据记录表")
public class SysCodeRuleNumber extends BaseModel {

    @Serial
    private static final long serialVersionUID = 111651468069229171L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField(value = "bill_id")
    private String billId;

    @TableField(value = "old_number")
    private String oldNumber;

    @TableField(value = "old_code_preview")
    private String oldCodePreview;
}
