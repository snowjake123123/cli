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
 * 报关单证修改-包裹与产品关联对象
 *
 * @author jiangzc
 * @since 2023-05-06
 */
@Setter
@Getter
@ToString
@ApiModel("报关单证修改-包裹与产品关联对象")
public class WmsDeclarationDocumentUpdateParcelGroupRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = -6242084153462610530L;

    @ApiModelProperty("随机id")
    private String uniqueRandomValue;

    @ApiModelProperty("包裹内产品id")
    private Long documentProductId;

    @ApiModelProperty("拣配包装单产品关联id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品海关编码")
    private String customsCode;

    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

    @ApiModelProperty("净重")
    private BigDecimal pdNetWeight;

    @ApiModelProperty("工厂直发初始数量")
    private BigDecimal initNum;

    @ApiModelProperty(value = "包装单位数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    @ApiModelProperty(value = "打包总数量")
    private BigDecimal totalPackingNum;

    @ApiModelProperty("包装方式")
    private String packageModes;

}
