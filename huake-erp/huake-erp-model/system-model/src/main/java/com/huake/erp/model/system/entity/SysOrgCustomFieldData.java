package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 公司自定义字段-数据(SysOrgCustomFieldData)表实体类
 *
 * @author wangkai
 * @since 2023-07-31
 */
@Data
@TableName(value = "sys_org_custom_field_data")
@ApiModel(value = "SysOrgCustomFieldData", description = "公司自定义字段-数据")
public class SysOrgCustomFieldData implements Serializable {
    @Serial
    private static final long serialVersionUID = 443333323549598305L;

    @ApiModelProperty(value = "主键")
    private Long orderId;

    @ApiModelProperty(value = "主键")
    private Long fieldId;

    @ApiModelProperty(value = "字段数据")
    private String fieldValue;
}

