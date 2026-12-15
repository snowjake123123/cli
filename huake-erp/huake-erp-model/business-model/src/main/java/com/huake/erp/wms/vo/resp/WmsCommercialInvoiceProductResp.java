package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationProductBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 商业发票产品信息返参
 *
 * @author jiangzc
 * @since 2023-06-01
 */
@Getter
@Setter
@ToString
@ApiModel("商业发票产品信息返参")
public class WmsCommercialInvoiceProductResp extends WmsDeclarationProductBase {

    @Serial
    private static final long serialVersionUID = -4674534742994417201L;

    /**
     * 海关编码
     */
    @ApiModelProperty("海关编码")
    private String customsCode;

    /**
     * 产品中文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String specsCnName;

    /**
     * 产品英文名称
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    /**
     * 产品英文型号
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 产品英文型号
     */
    @ApiModelProperty("产品英文型号")
    private String specsEnName;

    /**
     * 商业发票产品备注
     */
    @ApiModelProperty("商业发票产品备注")
    private String invoiceRemark;

    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("品牌ID")
    private Long brandId;

    @ApiModelProperty("品牌名称")
    private String brandName;

    @ApiModelProperty("销售订单id")
    private Long sourceSalesOrderId;

}
