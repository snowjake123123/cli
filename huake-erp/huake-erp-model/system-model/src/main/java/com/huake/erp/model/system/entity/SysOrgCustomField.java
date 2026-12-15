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
 * 公司自定义字段(SysOrgCustomField)表实体类
 *
 * @author wangkai
 * @since 2023-07-31
 */
@Data
@TableName(value = "sys_org_custom_field")
@ApiModel(value = "SysOrgCustomField", description = "公司自定义字段")
public class SysOrgCustomField implements Serializable {
    @Serial
    private static final long serialVersionUID = 480995048521359235L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "所属模块ID")
    private Long mdlId;

    @ApiModelProperty(value = "所属单据ID")
    private Long billId;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    @ApiModelProperty(value = "数据类型 1-文本 2-文本域 3-数值 4-金额 5-日期 6-下拉选择")
    private Integer dataType;

    @ApiModelProperty(value = "最大长度，日期与下拉选择不受影响")
    private Integer maxLength;

    @ApiModelProperty(value = "下拉选择内容, 多个内容以','分割")
    private String selections;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}

