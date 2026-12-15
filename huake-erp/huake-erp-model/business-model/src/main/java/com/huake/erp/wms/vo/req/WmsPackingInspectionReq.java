package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 修改拣配包装单产品合格数量参数
 *
 * @author jiangzc
 * @since 2023-05-10
 */
@Setter
@Getter
@ToString
@ApiModel("修改拣配包装单产品合格数量参数")
public class WmsPackingInspectionReq {

    @ApiModelProperty("拣配包装单id")
    private Long packingId;

    @ApiModelProperty("检验合格产品对象")
    private List<PdQualifiedNum> pdIdAndQualifiedNum;

    /**
     * 检验合格产品对象
     *
     * @since 2023-05-10
     */
    @Setter
    @Getter
    @ToString
    public static class PdQualifiedNum {
        @ApiModelProperty("产品id")
        private Long pdId;

        @ApiModelProperty(value = "拣配包装单和产品的关联id")
        private Long packingProductId;

        @ApiModelProperty("合格数量")
        private BigDecimal qualifiedNum;
    }
}
