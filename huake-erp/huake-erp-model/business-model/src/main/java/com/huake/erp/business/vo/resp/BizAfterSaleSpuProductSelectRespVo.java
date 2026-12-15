package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-06-04
 */
@Getter
@Setter
public class BizAfterSaleSpuProductSelectRespVo {


    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品图片路径")
    private String pdMainPath;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ApiModelProperty(value = "规格中文名称")
    private String specsCnName;

    @ApiModelProperty(value = "规格英文名称")
    private String specsEnName;

    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "保质期")
    private Integer sellByDate;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty(value = "来源单据id")
    private Long sourceBillId;

    @ApiModelProperty(value = "来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty(value = "来源单据日期")
    private Date sourceBillDate;

    @ApiModelProperty(value = " 1：新增本单产品， 2：新增")
    private Integer source;

}
