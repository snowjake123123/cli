package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 售后服务单是否可生成销售退货和退款单
 *
 * @author lw
 * @since 2024-12-09
 */
@Data
@ToString
@ApiModel(value = "BizAfterSalesIsGenerateVo", description = "售后服务单是否可生成销售退货和退款单")
public class BizAfterSalesIsGenerateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据类型 41-销售退货单 51-退款申请单")
    private Integer billType;
}

