package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存设置信息表
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PdInfoInventoryUpsertVo", description = "库存设置信息表新增/修改")
public class PdInfoInventoryUpsertVo implements Serializable {
    /**
     * 产品id
     */
    private Long pdId;

    /**
     * 默认仓库id
     */
    @ApiModelProperty(value = "默认仓库id")
    private Long warehouseId;

    /**
     * 最大库存
     */
    @ApiModelProperty(value = "最大库存")
    private Integer maxInventory;

    /**
     * 最小库存
     */
    @ApiModelProperty(value = "最小库存")
    private Integer minInventory;

    /**
     * 入库检验方式 0 全检 1 抽检 2 免检
     */
    @ApiModelProperty(value = "入库检验方式 0 全检 1 抽检 2 免检")
    private Integer inWarehouseType;

    /**
     * 入库抽检比例
     */
    @ApiModelProperty(value = "入库抽检比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal inWarehouseProportion;

    /**
     * 出库检验方式 0 全检 1 抽检 2 免检 3 在库天数
     */
    @ApiModelProperty(value = "出库检验方式 0 全检 1 抽检 2 免检 3 在库天数")
    private Integer outWarehouseType;

    /**
     * 出库抽检比例
     */
    @ApiModelProperty(value = "出库抽检比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal outWarehouseProportion;

    /**
     * 在库天数
     */
    @ApiModelProperty(value = "在库天数")
    private Integer outWarehouseDay;

    /**
     * 保质期类型 -取计量单位
     */
    @ApiModelProperty(value = "保质期类型 -计量单位")
    private String sellDateUnit;

    /**
     * 保质期
     */
    @ApiModelProperty(value = "保质期")
    private Integer sellByDate;

    @ApiModelProperty(value = "是否启用效期管理: 0 否 1 是")
    private Integer expiryEnabled;

}
