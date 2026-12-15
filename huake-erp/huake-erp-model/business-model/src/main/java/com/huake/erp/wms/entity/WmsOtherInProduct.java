package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.math.BigDecimal;
import java.util.List;

/**
 * 其它入库产品行。
 */
@Getter
@Setter
@TableName("wms_other_in_product")
@ApiModel(value = "WmsOtherInProduct", description = "其它入库产品行")
public class WmsOtherInProduct extends WmsOtherProduct {

    @ApiModelProperty("WMS生成的系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;

    private BigDecimal entryUnitPrice;

    private BigDecimal entryCost;

    @Valid
    @TableField(exist = false)
    private List<WmsOtherInPositionSel> positionSelList;
}
