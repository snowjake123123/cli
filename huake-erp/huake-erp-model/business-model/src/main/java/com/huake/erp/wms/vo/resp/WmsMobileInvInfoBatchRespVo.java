package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 手机端-单据产品库位批次卡片（系统批次、外部批次、批次来源与拣货数量）。
 *
 * @author 杨海生
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("手机端-单据产品库位批次卡片")
public class WmsMobileInvInfoBatchRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 系统批次号
     */
    @ApiModelProperty(value = "系统批次号")
    private String systemBatchNo;

    /**
     * 外部批次号，为空时前端展示"/"
     */
    @ApiModelProperty(value = "外部批次号，为空时前端展示斜杠")
    private String externalBatchNo;

    /**
     * 批次来源：1 采购，2 生产，3 委外，4 其他，5 期初，6 退货
     */
    @ApiModelProperty(value = "批次来源：1 采购，2 生产，3 委外，4 其他，5 期初，6 退货")
    private Integer systemBatchType;

    /**
     * 拣货数量，即该批次本次分配数量
     */
    @ApiModelProperty(value = "拣货数量，即该批次本次分配数量")
    private BigDecimal pickQuantity;
}
