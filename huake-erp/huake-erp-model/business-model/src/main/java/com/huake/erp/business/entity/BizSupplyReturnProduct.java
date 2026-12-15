package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 供应退货产品信息表实体类。
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "biz_supply_return_product")
@ApiModel(value = "BizSupplyReturnProduct", description = "采购/生产供应退货产品信息")
public class BizSupplyReturnProduct extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = -20738319567204243L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "单据类型 42-采购退货单 43-生产退货单")
    private Integer billType;

    @ApiModelProperty(value = "单据状态: 1-未完成 2-执行中 3-已完成")
    @TableField(exist = false)
    private Integer billStatus;

    @ApiModelProperty(value = "产品对应的发货单ID")
    private Long invoiceId;

    @ApiModelProperty(value = "产品对应的采购订单ID")
    private Long purchaseId;

    @ApiModelProperty(value = "产品对应的生产任务单ID")
    private Long productionId;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "入库数量", notes = "采购退货单/生产退货单 字段")
    private BigDecimal entryCount;

    /**
     * 实际生产数量（生产退货单取源生产订单产品行的 actual_num，保存时落库快照）
     */
    @ApiModelProperty(value = "实际生产数量", notes = "生产退货单 字段")
    @TableField(exist = false)
    private BigDecimal productionCount;

    @ApiModelProperty(value = "售后类型 - 基础资料ID")
    private Long afterSalesTypeId;

    @ApiModelProperty(value = "售后类型")
    private String afterSalesType;

    @ApiModelProperty(value = "售后原因 - 基础资料ID")
    private Long afterSalesReasonId;

    @ApiModelProperty(value = "售后原因")
    private String afterSalesReason;

    @ApiModelProperty(value = "退货原因 - 基础资料ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long returnReasonId;

    @ApiModelProperty(value = "退货原因")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String returnReason;

    @ApiModelProperty(value = "备货方式 0-库存 1-采购 2-生产")
    private Integer stockUp;

    @ApiModelProperty(value = "出库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date outboundDate;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty(value = "备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    @ApiModelProperty(value = "标品退货批次明细")
    @TableField(exist = false)
    private List<BizSupplyReturnBatch> normBatchList;

    @ApiModelProperty(value = "赠品退货批次明细")
    @TableField(exist = false)
    private List<BizSupplyReturnBatch> giftBatchList;

    @ApiModelProperty(value = "次品退货批次明细")
    @TableField(exist = false)
    private List<BizSupplyReturnBatch> inferiorBatchList;

    @ApiModelProperty(value = "单价")
    @TableField(exist = false)
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "金额")
    @TableField(exist = false)
    private BigDecimal amount;

    @ApiModelProperty(value = "币别")
    @TableField(exist = false)
    private String currencyName;

    @ApiModelProperty(value = "销售订单编号")
    @TableField(exist = false)
    private String saleCode;

    @ApiModelProperty(value = "厂家货号")
    @TableField(exist = false)
    private String factoryNum;

    @ApiModelProperty(value = "生产/交货周期（天）")
    @TableField(exist = false)
    private Integer cycle;

    /**
     * 出库单编号
     */
    @ApiModelProperty(value = "出库单编号")
    @TableField(exist = false)
    private String outboundCode;

    /**
     * 退货数量（标品+赠品+次品批次退货数量合计，由批次明细派生回显，不落库）
     */
    @ApiModelProperty(value = "退货数量", notes = "由标品/赠品/次品批次明细合计派生，不持久化")
    @TableField(exist = false)
    private BigDecimal returnsCount;

    public String groupByWhsTypeSkuPd(WarehouseTypeEnum warehouseType) {
        return "" + warehouseType.getValue() + super.getSkuPdId();
    }

    public BigDecimal returnQuantity() {
        return returnQuantity(normBatchList).add(returnQuantity(giftBatchList)).add(returnQuantity(inferiorBatchList));
    }

    public BigDecimal returnQuantity(WarehouseTypeEnum warehouseType) {
        if (WarehouseTypeEnum.STANDARD.equals(warehouseType)) {
            return returnQuantity(normBatchList);
        }
        if (WarehouseTypeEnum.GIVEAWAYS.equals(warehouseType)) {
            return returnQuantity(giftBatchList);
        }
        if (WarehouseTypeEnum.DEFECTIVE.equals(warehouseType)) {
            return returnQuantity(inferiorBatchList);
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal returnQuantity(List<BizSupplyReturnBatch> batches) {
        if (batches == null) {
            return BigDecimal.ZERO;
        }
        return batches.stream()
                .map(BizSupplyReturnBatch::getReturnQty)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

