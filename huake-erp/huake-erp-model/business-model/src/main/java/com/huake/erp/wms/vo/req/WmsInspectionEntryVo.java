package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 检验回填入库入参
 *
 * @author kimi
 * @since 2023-08-05
 **/
@Getter
@Setter
@ToString
public class WmsInspectionEntryVo {
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    private Long skuPdId;
    /**
     * 退货入库产品行ID，用于同SKU多批次退货入库的质检回填。
     */
    private Long sourceEntryProductId;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;
    /**
     * 检验结果
     */
    @ApiModelProperty("检验结果")
    private Integer inspectionResult;

    public String groupPdSkuPd() {
        return "" + pdId + skuPdId;
    }
}
