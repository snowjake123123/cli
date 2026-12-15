package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 修改报关单证基础信息参数
 *
 * @author jiangzc
 * @since 2024-12-25
 */
@Getter
@Setter
@ToString
@ApiModel("修改报关单证基础信息参数")
public class WmsDeclarationDocumentsBaseUpdateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1163123494329612293L;

    @ApiModelProperty
    private Long documentId;

    @ApiModelProperty(value = "币别id")
    private Long currencyId;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "选中的销售订单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty("产品金额合计")
    private BigDecimal totalProductAmount;

    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty(value = "产品合并状态")
    private Boolean productMergedStatus;

    @ApiModelProperty(value = "客户地址")
    private String customerAddress;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("制单人名称")
    private String createName;
}
