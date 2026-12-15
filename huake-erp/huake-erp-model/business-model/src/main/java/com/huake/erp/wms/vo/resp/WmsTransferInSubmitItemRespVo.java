package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 调拨入库提交单项结果：按 sourceLineKey 对应
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInSubmitItemRespVo", description = "调拨入库提交单项结果")
public class WmsTransferInSubmitItemRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("ERP 调拨出库实际货源明细 ID")
    private Long sourceTransferDetailId;

    @ApiModelProperty("调拨出库货源稳定键")
    private String sourceLineKey;

    @ApiModelProperty("本次实收数量")
    private BigDecimal receivedQty;

    @ApiModelProperty("本次在途冲减数量")
    private BigDecimal inTransitOffsetQty;

    @ApiModelProperty("继承的原系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("继承的原外部批次号")
    private String externalBatchNo;

    @ApiModelProperty("单项处理状态")
    private Integer itemStatus;

    @ApiModelProperty("单项处理提示，可为空")
    private List<String> warnings;

}
