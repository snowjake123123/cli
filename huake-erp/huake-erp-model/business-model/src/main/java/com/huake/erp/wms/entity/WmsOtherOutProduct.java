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
 * 其它出库产品行。
 */
@Getter
@Setter
@TableName("wms_other_out_product")
@ApiModel(value = "WmsOtherOutProduct", description = "其它出库产品行")
public class WmsOtherOutProduct extends WmsOtherProduct {

    @ApiModelProperty("出库数量")
    private BigDecimal outCount;

    private BigDecimal outboundUnitPrice;

    private BigDecimal outboundCost;

    @TableField(exist = false)
    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    @Valid
    @TableField(exist = false)
    private List<WmsOtherOutPositionSel> positionSelList;

    /**
     * 仓位批次明细的旧前端契约别名。
     *
     * <p>入参承接前端提交的 freightSpaceList 字段名；出参在明细已加载时
     * 以同一字段名输出 positionSelList，前端无需调整字段名。</p>
     */
    @TableField(exist = false)
    private List<WmsOtherOutPositionSel> freightSpaceList;

    /**
     * 旧前端契约字段名输出：未显式赋值时回读仓位批次明细。
     */
    public List<WmsOtherOutPositionSel> getFreightSpaceList() {
        return freightSpaceList != null ? freightSpaceList : positionSelList;
    }
}
