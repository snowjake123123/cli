package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 其它出库仓位明细。
 */
@Getter
@Setter
@TableName("wms_other_out_position_sel")
@ApiModel(value = "WmsOtherOutPositionSel", description = "其它出库仓位明细")
public class WmsOtherOutPositionSel extends WmsOtherPositionSel {

    @NotNull(message = "{NotNull.WmsOtherOutPositionSel.positionId}")
    private Long positionId;

    /**
     * 仓位ID的旧前端契约别名，值同 positionId。
     *
     * <p>仅用于仓位弹窗查询、详情查看与保存入参的接口字段兼容，不落库。</p>
     */
    @TableField(exist = false)
    @ApiModelProperty("仓位ID（旧前端契约字段，值同positionId）")
    private Long freightSpaceId;

    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("系统批次来源类型: 1采购 2生产 3委外 4其它 5期初")
    private Integer systemBatchType;

    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

}
