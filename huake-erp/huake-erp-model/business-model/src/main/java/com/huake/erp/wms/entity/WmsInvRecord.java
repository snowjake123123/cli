package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * 库存操作记录公共字段
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
public class WmsInvRecord implements Serializable {
    @Serial
    private static final long serialVersionUID = -2654999360245211902L;

    @ApiModelProperty(value = "库存ID")
    private Long invId;

    @ApiModelProperty(value = "关联订单ID")
    private Long relationId;

    @ApiModelProperty(value = "操作数量")
    private BigDecimal operateCount;


    @ApiModelProperty(value = "操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Timestamp operateTime;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    /**
     * 仓库ID
     */
    @TableField(exist = false)
    private Long warehouseId;

    /**
     * 仓库类型 1-标准 2-赠品 3-次品 4-直发仓库
     */
    @TableField(exist = false)
    private Integer warehouseType;

    /**
     * 仓位ID
     */
    @TableField(exist = false)
    private Long positionId;

    /**
     * 产品ID
     */
    @TableField(exist = false)
    private Long pdId;


    @ApiModelProperty("skuPdId")
    @TableField(exist = false)
    private Long skuPdId;

    public void setOperateTime(Long operateTime) {
        this.operateTime = new Timestamp(operateTime);
    }

    public void setOperateTime(Timestamp operateTime) {
        this.operateTime = operateTime;
    }

    public String groupBySkuPdWhs() {
        return "" + this.skuPdId + this.warehouseId;
    }

    public String groupBySkuPdWhsPos() {
        return "" + this.skuPdId + this.warehouseId + this.positionId;
    }

}
