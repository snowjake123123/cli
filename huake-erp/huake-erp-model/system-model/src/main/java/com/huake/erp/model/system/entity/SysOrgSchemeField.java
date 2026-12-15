package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 公司全局页面字段配置(SysOrgSchemeField)表实体类
 *
 * @author wangkai
 * @since 2023-08-03
 */
@Data
@TableName(value = "sys_org_scheme_field")
@ApiModel(value = "SysOrgSchemeField", description = "公司全局页面字段配置")
public class SysOrgSchemeField implements Serializable {
    @Serial
    private static final long serialVersionUID = 812282865947243535L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "字段方案ID")
    private Long schemeId;

    @ApiModelProperty(value = "字段ID")
    private Long fieldId;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "1-开启 0-关闭")
    private Boolean isShow;

    @ApiModelProperty(value = "1-隐藏 0-显示")
    private Boolean isHidden;

    @ApiModelProperty(value = "排序")
    private Integer sort;
}

