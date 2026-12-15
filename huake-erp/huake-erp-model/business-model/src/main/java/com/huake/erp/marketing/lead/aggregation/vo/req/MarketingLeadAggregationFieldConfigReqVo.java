package com.huake.erp.marketing.lead.aggregation.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合字段配置入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationFieldConfigReqVo", description = "线索聚合字段配置入参")
public class MarketingLeadAggregationFieldConfigReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8819727036673078867L;

    @ApiModelProperty("字段配置ID")
    private Long fieldId;

    @ApiModelProperty("字段编码")
    private String fieldCode;

    @ApiModelProperty("字段名称")
    private String fieldName;

    @ApiModelProperty("字段类型：text/tel/email/textarea")
    private String fieldType;

    @ApiModelProperty("字段长度限制")
    private Integer length;

    @ApiModelProperty("是否显示：false否 true是")
    private Boolean showFlag;

    @ApiModelProperty("是否必填：false否 true是")
    private Boolean requiredFlag;
}
