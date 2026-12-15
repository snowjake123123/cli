package com.huake.erp.wms.vo.resp;


import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsIbdPdVo extends BizCommonSkuSnapshotVo {
    private static final long serialVersionUID = -25191361461781252L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * 产品skuid
     */
    @ApiModelProperty("产品skuid")
    private Long skuPdId;
    /**
     * 产品skucode
     */
    @ApiModelProperty("产品skucode")
    private String skuPdCode;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 待入库
     */
    @ApiModelProperty("待入库")
    private BigDecimal unEntryCount;
    /**
     * 入库数量
     */
    @ApiModelProperty("入库数量")
    private BigDecimal entryCount;
    /**
     * 到货数量
     */
    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;
    /**
     * 检验结果
     */
    @ApiModelProperty("检验结果")
    private Integer inspectionResult;
    /**
     * 冻结数量
     */
    @ApiModelProperty("冻结数量")
    private BigDecimal needFreezeNum = BigDecimal.ZERO;
    /**
     * 生产成本
     */
    @ApiModelProperty("生产成本")
    private BigDecimal productionCost;
    /**
     * 入库单价
     */
    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;
    private BigDecimal unitPrice;
    /**
     * 入库成本
     */
    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 仓位选择集合
     */
    @ApiModelProperty("仓位选择集合")
    private List<WmsIbdPosSel> freightSpaceList;

    public String groupPdSkuPd() {
        return "" + pdId + skuPdId;
    }

    @Data
    public static class WmsIbdPosSel {
        private static final long serialVersionUID = -1135924059587073355L;

        /**
         * 主键id
         */
        @ApiModelProperty("主键id")
        private Long positionSelId;
        /**
         * 仓位id
         */
        @ApiModelProperty("仓位id")
        private Long freightSpaceId;
        /**
         * 仓位编码
         */
        @ApiModelProperty("仓位编码")
        private String positionCode;

        @ApiModelProperty("存储数量")
        private BigDecimal count;
    }
}

