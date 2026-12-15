package com.huake.erp.marketing.lead.aggregation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 官网自定义配置信息
 *
 * @author heyangyang
 * @since 2026-08-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("marketing_lead_aggregation_custom_field_config")
@ApiModel(value = "MarketingLeadAggregationCustomFieldConfig对象", description = "官网自定义配置信息")
public class MarketingLeadAggregationCustomFieldConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 字段配置ID
    */
    @ApiModelProperty(value = "字段配置ID")
    @TableId(value = "field_id", type = IdType.ASSIGN_ID)
    private Long fieldId;

    /**
    * 来源配置ID
    */
    @ApiModelProperty(value = "来源配置ID")
    private Long sourceId;

    /**
    * 字段编码
    */
    @ApiModelProperty(value = "字段编码")
    private String fieldCode;

    /**
    * 字段名称
    */
    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    /**
    * 字段类型：text/tel/email/textarea
    */
    @ApiModelProperty(value = "字段类型：0、default(String), 1、Number(数字类型)")
    private Integer fieldType;

    /**
    * 租户ID
    */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;


}
