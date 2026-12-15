package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 调拨入库 SKU 在途外部批次下拉选项：一个系统批次下的一个外部批次在途剩余。
 *
 * <p>数据源为该调拨单关联出库货源的在途剩余量，不是目的仓现存库存批次；
 * 同一系统批次 + 外部批次命中多条来源明细时剩余量为合计。</p>
 *
 * @author 杨海生
 * @since 2026-09-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInBatchExternalOptionRespVo", description = "调拨入库SKU在途外部批次下拉选项")
public class WmsTransferInBatchExternalOptionRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 来源外部批次号；来源无外部批次时为空串
     */
    @ApiModelProperty("来源外部批次号；来源无外部批次时为空串")
    private String externalBatchNo;

    /**
     * 该外部批次（批次对）的当前在途剩余量，保存时批次对合计不得超过该值
     */
    @ApiModelProperty("该外部批次（批次对）的当前在途剩余量，保存时批次对合计不得超过该值")
    private BigDecimal remainingQty;

    /**
     * 来源外部批次生产日期只读回显；无外部批次或未维护效期时为 null
     */
    @ApiModelProperty("来源外部批次生产日期只读回显；无外部批次或未维护效期时为 null")
    private LocalDate productionDate;

    /**
     * 来源外部批次失效日期只读回显；无外部批次或未维护效期时为 null
     */
    @ApiModelProperty("来源外部批次失效日期只读回显；无外部批次或未维护效期时为 null")
    private LocalDate expiryDate;

}
