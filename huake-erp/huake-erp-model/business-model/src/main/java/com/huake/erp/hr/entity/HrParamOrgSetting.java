package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@Data
@TableName("hr_param_org_setting")
@ApiModel(value = "HR参数-组织设置")
public class HrParamOrgSetting {

    @TableId(value = "setting_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("参数键")
    private String paramKey;

    @ApiModelProperty("组织设置的值")
    private String paramValue;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
