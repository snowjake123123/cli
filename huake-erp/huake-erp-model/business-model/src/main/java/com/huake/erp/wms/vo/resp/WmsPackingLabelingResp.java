package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-03-30
 */

@Setter
@Getter
@ToString
@ApiModel("拣配包装单箱体打印反参")
public class WmsPackingLabelingResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -8472655799266961791L;

    @ApiModelProperty("拣配包装单单号")
    private String billCode;

    @ApiModelProperty("拣配包装单制单人")
    private String createName;

    @ApiModelProperty("发货件数描述")
    private String description;

    @ApiModelProperty("销售订单号")
    private String saleOrderCodes;

    @ApiModelProperty("销售订单制单人")
    private String saleOrderCreateNames;

    @ApiModelProperty("产品名称")
    private String pdName;

    @ApiModelProperty("产品数量")
    private BigDecimal pdCount;

}
