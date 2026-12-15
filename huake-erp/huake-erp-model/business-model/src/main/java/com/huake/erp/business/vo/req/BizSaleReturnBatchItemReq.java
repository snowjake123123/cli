package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售退货批次选择项；批次身份由服务端按稳定键重新取得。
 *
 * @author 杨海生
 * @since 2026-08-21
 */
@Data
@ToString
@ApiModel(value = "BizSaleReturnBatchItemReq", description = "销售退货批次选择项")
public class BizSaleReturnBatchItemReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("WMS可退批次稳定键")
    private String returnableBatchKey;

    @ApiModelProperty("本次退货数量")
    private BigDecimal returnQuantity;
}
