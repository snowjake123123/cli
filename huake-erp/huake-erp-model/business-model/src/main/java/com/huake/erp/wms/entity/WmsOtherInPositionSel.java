package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 其它入库仓位明细。
 */
@Getter
@Setter
@TableName("wms_other_in_position_sel")
@ApiModel(value = "WmsOtherInPositionSel", description = "其它入库仓位明细")
public class WmsOtherInPositionSel extends WmsOtherPositionSel {

    /**
     * 仓位id。
     *
     * <p>非必填：仓库未启用仓位管理时可只录入仓库级外部批次，不传仓位id，保存时后端归一为 0；
     * 启用仓位管理的仓库由服务层校验必填且大于 0。</p>
     */
    @ApiModelProperty("仓位id；未启用仓位管理时不传，保存时归一为0")
    private Long positionId;

    private String systemBatchNo;

    private Integer systemBatchType;

    private String externalBatchNo;

    private LocalDate productionDate;

    private LocalDate expiryDate;

    private BigDecimal entryUnitPrice;

    private BigDecimal entryCost;

    private Long costSourceLayerId;

}
