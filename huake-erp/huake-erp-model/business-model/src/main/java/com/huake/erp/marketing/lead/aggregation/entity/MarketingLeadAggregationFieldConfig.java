package com.huake.erp.marketing.lead.aggregation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合字段配置
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@TableName(value = "marketing_lead_aggregation_field_config")
@ApiModel(value = "MarketingLeadAggregationFieldConfig", description = "线索聚合字段配置")
public class MarketingLeadAggregationFieldConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 3075734370804442916L;

    @TableId(value = "field_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("字段配置ID")
    private Long fieldId;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("字段编码")
    private String fieldCode;

    @ApiModelProperty("字段名称")
    private String fieldName;

    @ApiModelProperty("字段类型：text/tel/email/textarea")
    private String fieldType;

    @TableField("field_length")
    @ApiModelProperty("字段长度限制")
    private Integer length;

    @ApiModelProperty("是否显示：false否 true是")
    private Boolean showFlag;

    @ApiModelProperty("是否必填：false否 true是")
    private Boolean requiredFlag;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
