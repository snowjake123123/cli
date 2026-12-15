package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.wms.enums.WmsInvSourceEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存表(WmsInvBase)表实体类
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
@TableName(value = "wms_inv_base")
@ApiModel(value = "WmsInvBase", description = "库存表")
public class WmsInvBase implements Serializable {
    @Serial
    private static final long serialVersionUID = 827046366524220209L;

    @TableId(value = "inv_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long invId;

    @ApiModelProperty(value = "仓库ID")
    private Long warehouseId;

    @ApiModelProperty(value = "仓位ID")
    private Long positionId;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "库存总数")
    private BigDecimal invCount;

    @ApiModelProperty(value = "可用数量")
    private BigDecimal avlCount;

    @ApiModelProperty(value = "冻结数量")
    private BigDecimal frzCount;

    @ApiModelProperty("锁定数量")
    private BigDecimal lockCount;

    /**
     * @see WmsInvSourceEnum
     */
    @ApiModelProperty(value = "库存来源")
    private Integer sourceType;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    public String getSkuUniqueKey() {
        return "" + this.warehouseId + this.positionId + this.skuPdId;
    }

    public String groupBySkuPdWhs() {
        return "" + this.skuPdId + this.warehouseId;
    }
}

