package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 手机端-库存余额批次信息卡片。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额批次信息卡片")
public class WmsMobileInvBatchRespVo {

    /**
     * 系统批次号
     */
    @ApiModelProperty(value = "系统批次号")
    private String systemBatchNo;

    /**
     * 外部批次号
     */
    @ApiModelProperty(value = "外部批次号")
    private String externalBatchNo;

    /**
     * 系统批次类型（批次来源）
     */
    @ApiModelProperty(value = "系统批次类型（批次来源）")
    private Integer systemBatchType;

    /**
     * 批次库存合计
     */
    @ApiModelProperty(value = "批次库存合计")
    private BigDecimal totalCount;

    /**
     * 批次下各仓位的库存数量
     */
    @ApiModelProperty(value = "批次下各仓位的库存数量")
    private List<WmsMobileInvBatchPositionRespVo> positions;
}
