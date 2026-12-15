package com.huake.erp.business.vo.req.inq;


import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 销售询价单修改建档产品信息
 *
 * @author heyangyang
 * @since 2026-01-13
 */

@Getter
@Setter
public class InqSaleInquiryProductSpuArchiveVo implements Serializable {

    @ApiModelProperty("销售询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "主键id")
    private Long inquiryProductId;

    @ApiModelProperty(value = "产品id（已建档产品ID，未建档则为空）")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品名称（限长50）")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号（限长50）")
    private String pdCnModel;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;


}
