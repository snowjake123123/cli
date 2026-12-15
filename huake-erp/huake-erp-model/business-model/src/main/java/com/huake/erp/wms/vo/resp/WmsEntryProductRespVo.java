package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsEntryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Setter
@Getter
@ToString
@ApiModel(value = "WmsEntryProductRespVo", description = "WmsEntryProductRespVo")
public class WmsEntryProductRespVo extends WmsEntryProduct {
    @ApiModelProperty(value = "包装件数")
    private Integer packageNum;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;
}
