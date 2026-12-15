package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.AssertTrue;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 调拨入库落位保存单项：一个来源批次落到一个目的仓位
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInPlacementSaveItemReqVo", description = "调拨入库落位保存单项")
public class WmsTransferInPlacementSaveItemReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ERP 落位记录 ID；修改已有行时可传，新增草稿前为空
     */
    @ApiModelProperty("ERP 落位记录 ID；修改已有行时可传，新增草稿前为空")
    private Long placementId;

    /**
     * 目的仓位 ID；未启用仓位管理时兼容空值并由后端规范化为 0
     */
    @ApiModelProperty("目的仓位 ID；未启用仓位管理时兼容空值并由后端规范化为 0")
    private Long positionId;

    /**
     * 本行落位数量，非空集合中必须大于 0
     */
    @ApiModelProperty("本行落位数量，非空集合中必须大于 0")
    private BigDecimal quantity;

    /**
     * 调拨入库数量；兼容老前端字段
     */
    @ApiModelProperty("调拨入库数量；兼容老前端字段")
    private BigDecimal transferCount;

    /**
     * 来源系统批次号；批次开关开启且按 SKU 保存时必填，用于定位来源货源明细；批次开关关闭时忽略
     */
    @ApiModelProperty("来源系统批次号；批次开关开启且按 SKU 保存时必填，用于定位来源货源明细；批次开关关闭时忽略")
    private String systemBatchNo;

    /**
     * 来源外部批次号；批次开关开启且按 SKU 保存时允许空串（来源无外部批次）；批次开关关闭时忽略
     */
    @ApiModelProperty("来源外部批次号；批次开关开启且按 SKU 保存时允许空串（来源无外部批次）；批次开关关闭时忽略")
    private String externalBatchNo;

    /**
     * 兼容新老数量字段并统一执行正数校验。
     *
     * @return 数量是否合法
     */
    @AssertTrue(message = "{Min.WmsTransferInPlacementSaveItemReqVo.quantity}")
    public boolean isQuantityValid() {
        BigDecimal value = getEffectiveQuantity();
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * 新字段优先，未传时读取老字段。
     *
     * @return 实际落位数量
     */
    public BigDecimal getEffectiveQuantity() {
        return quantity == null ? transferCount : quantity;
    }

}
