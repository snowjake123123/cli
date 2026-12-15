package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 组织全局字段
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Data
@TableName(value = "sys_org_field")
@ApiModel(value = "sysOrgField", description = "组织全局字段")
public class SysOrgField implements Serializable {

    @Serial
    private static final long serialVersionUID = 2610662955047090973L;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "字段ID(系统字段ID/自定义字段ID)")
    private Long fieldId;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "字段类型 1-系统字段 2-自定义字段")
    private Integer fieldType;

    @ApiModelProperty(value = "是否启用 1-是 0-否")
    private Boolean isEnable;

    @ApiModelProperty(value = "是否必录 1-是 0-否")
    private Boolean isRequired;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "创建人")
    @JsonIgnore
    private Long createBy;

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JsonIgnore
    private Date updateTime;

    @ApiModelProperty(value = "更新人")
    @JsonIgnore
    private Long updateBy;

    @ApiModelProperty(value = "更新人名称")
    @JsonIgnore
    private String updateName;
}

