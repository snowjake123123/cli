package com.huake.erp.wms.entity;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.wms.vo.resp.WmsIbdPdVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 销售退货入库单和产品的关联表、
 *
 * @author kimi
 * @since 2025-09-11
 **/
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_sale_return_entry_product")
@ApiModel(value = "WmsSaleReturnEntryProduct", description = "销售退货入库单和产品的关联表-实体类")
public class WmsSaleReturnEntryProduct extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;
    /**
     * 主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("产品分类名称")
    @TableField(exist = false)
    private String categoryName;
    /**
     * 订单数量
     */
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
    private BigDecimal warehouseEntryCount;

    /**
     * 到货数量
     */
    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;
    /**
     * 币别id
     */
    @ApiModelProperty("币别id")
    private Long currencyId;
    /**
     * 币别名称
     */
    @ApiModelProperty("币别名称")
    private String currencyName;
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
     * 仓位选择集合
     */
    @ApiModelProperty("仓位选择集合")
    @TableField(exist = false)
    @Valid
    private List<WmsSaleReturnEntryPositionSel> positionSelList;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;

    @ApiModelProperty("仓库名称")
    @TableField(exist = false)
    private String warehouseName;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    @TableField(exist = false)
    private Long warehouseId;

    @ApiModelProperty("销售退货批次选择明细ID")
    private Long sourceSaleReturnProductBatchId;

    @ApiModelProperty("WMS可退来源批次稳定键")
    private String sourceReturnableBatchKey;

    @ApiModelProperty("原出库来源单据类型")
    private Integer sourceOutboundBillType;

    @ApiModelProperty("原出库来源单据ID")
    private Long sourceOutboundBillId;

    @ApiModelProperty("原出库来源单据编号")
    private String sourceOutboundBillCode;

    @ApiModelProperty("原出库来源产品行ID")
    private Long sourceOutboundLineId;

    @ApiModelProperty("原系统批次号")
    private String sourceSystemBatchNo;

    @ApiModelProperty("原系统批次类型")
    private Integer sourceSystemBatchType;

    @ApiModelProperty("原外部批次号")
    private String sourceExternalBatchNo;

    @ApiModelProperty("原生产日期")
    private LocalDate sourceProductionDate;

    @ApiModelProperty("原失效日期")
    private LocalDate sourceExpiryDate;

    public WmsIbdPdVo buildEntryPd() {
        WmsIbdPdVo ibdPdVo = new WmsIbdPdVo();
        BeanUtil.copyProperties(this, ibdPdVo);
        ibdPdVo.setEntryCount(this.getWarehouseEntryCount());
        ibdPdVo.setFreightSpaceList(BeanUtil.copyToList(this.getPositionSelList(), WmsIbdPdVo.WmsIbdPosSel.class));
        return ibdPdVo;
    }

    public String groupPdSkuPd() {
        return "" + super.getPdId() + super.getSkuPdId();
    }

}

