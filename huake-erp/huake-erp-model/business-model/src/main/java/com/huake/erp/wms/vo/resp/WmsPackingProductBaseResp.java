package com.huake.erp.wms.vo.resp;

import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 拣配包装单公共返参
 *
 * @author jiangzc
 * @since 2023-04-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("拣配包装单相关产品公共信息反参")
public class WmsPackingProductBaseResp extends WmsProductCommonBase {

    @Serial
    private static final long serialVersionUID = -6325092366809590614L;

    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    @NoFormatBigDecimal
    private BigDecimal orderNum;
    /**
     * 发货数量
     */
    @ApiModelProperty("发货数量")
    @NoFormatBigDecimal
    private BigDecimal sendNum;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    @NoFormatBigDecimal
    private BigDecimal qualifiedNum;
    /**
     * 包装数量
     */
    @ApiModelProperty("包装数量")
    @NoFormatBigDecimal
    private BigDecimal packingNum;

    /**
     * 销售订单编号
     */
    @ApiModelProperty("销售订单编号")
    private String saleOrderCode;

    @ApiModelProperty("出库单价")
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty("出库成本")
    private BigDecimal outboundCost;
    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    private Long saleOrderId;
    /**
     * 销售订单类型
     */
    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

}
