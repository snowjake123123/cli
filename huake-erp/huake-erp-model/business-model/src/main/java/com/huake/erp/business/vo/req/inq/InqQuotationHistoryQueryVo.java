package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 历史报价查询请求VO
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Data
@ApiModel("历史报价查询请求VO")
public class InqQuotationHistoryQueryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.InqQuotationHistoryQueryVo.quotationId}")
    @ApiModelProperty(value = "报价行ID", required = true)
    private Long quotationId;

    @ApiModelProperty(value = "查询类型：0-销售端，1-采购端")
    private Integer queryType = 0;
}
