package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.wms.entity.WmsInQualityInspectionProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * @author xiaokang
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "入库检验单产品信息", description = "入库检验单产品信息")
public class WmsInQualityInspectionProductVo extends WmsInQualityInspectionProduct {

    @Serial
    private static final long serialVersionUID = -825550457314721093L;

    /**
     * 产品数量
     */
    @ApiModelProperty("产品数量")
    private BigDecimal pdNum;
    /**
     * 单价
     */
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

}
