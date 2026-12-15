package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装单分配足额校验结果。
 */
@Getter
@Setter
@ApiModel("拣配包装单分配足额校验结果")
public class WmsPackingAllocationCheckRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("拣配包装单 ID")
    private Long packingId;

    @ApiModelProperty("分配是否足额")
    private Boolean sufficient;

    @ApiModelProperty("分配不足明细")
    private List<ShortageItem> shortageItems;

    @Getter
    @Setter
    @ApiModel("拣配包装单分配不足明细")
    public static class ShortageItem implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("拣配包装单产品行 ID")
        private Long packingProductId;

        @ApiModelProperty("SKU 产品 ID")
        private Long skuPdId;

        @ApiModelProperty("SKU 编码")
        private String skuPdCode;

        @ApiModelProperty("需求数量")
        private BigDecimal requiredQuantity;

        @ApiModelProperty("有效分配数量")
        private BigDecimal allocatedQuantity;

        @ApiModelProperty("不足数量")
        private BigDecimal shortageQuantity;
    }
}
