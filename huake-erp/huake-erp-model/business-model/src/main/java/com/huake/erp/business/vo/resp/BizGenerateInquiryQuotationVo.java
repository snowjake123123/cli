package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 生成下游报价ID Vo
 *
 * @author xiaokang
 * @since 2026-01-20
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("生成采购询价单vo")
public class BizGenerateInquiryQuotationVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4639841608610588020L;

    @ApiModelProperty("报价id")
    private Long id;

    @ApiModelProperty("产品")
    private Long pdId;

    @ApiModelProperty(value = "询价单ID")
    private Long inquiryId;

    @ApiModelProperty(value = "下游单据类型")
    private Integer billType;
}
