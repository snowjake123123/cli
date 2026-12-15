package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应退货批次明细实体。
 *
 * <p>只保存 ERP 业务身份，不保存 WMS 内部分配/余额/变动明细 ID 与 operationId。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Data
@TableName(value = "biz_supply_return_batch")
@ApiModel(value = "BizSupplyReturnBatch", description = "供应退货批次明细")
public class BizSupplyReturnBatch implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "退货单ID")
    private Long billId;

    @ApiModelProperty(value = "退货单类型")
    private Integer billType;

    @ApiModelProperty(value = "退货单产品行ID")
    private Long productId;

    @ApiModelProperty(value = "来源订单ID")
    private Long sourceOrderId;

    @TableField(exist = false)
    @ApiModelProperty(value = "来源订单编号(生产任务单/采购订单编号，候选查询携带，不持久化)")
    private String sourceOrderCode;

    @ApiModelProperty(value = "入库单据类型 11-采购入库单 108-生产入库单")
    private Integer inboundBillType;

    @ApiModelProperty(value = "入库单据ID")
    private Long inboundBillId;

    @ApiModelProperty(value = "入库单据编号")
    private String inboundBillCode;

    @TableField(exist = false)
    @ApiModelProperty(value = "入库单据制单人ID")
    private Long inboundBillCreatorId;

    @ApiModelProperty(value = "入库单据产品行ID")
    private Long inboundBillProductId;

    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "仓库类型 1-标品 2-赠品 3-次品")
    private Integer warehouseType;

    @ApiModelProperty(value = "系统批次号")
    private String systemBatchNo;

    @ApiModelProperty(value = "外部批次号")
    private String externalBatchNo;

    @ApiModelProperty(value = "批次入库数量快照")
    private BigDecimal inboundQty;

    @ApiModelProperty(value = "历史已退数量(保存时快照)")
    private BigDecimal returnedQty;

    /**
     * 可退数量快照：min(入库净数量-历史已退, 公共库存可分配)。
     * 提交复核时按候选现算口径定格落库；未完成单据查询实时现算，
     * 执行中、已完成单据查询直接读取本列。
     */
    @ApiModelProperty(value = "可退数量快照(min(入库净数量-历史已退,公共库存可分配)，提交复核定格)")
    private BigDecimal returnableQty;

    @ApiModelProperty(value = "本次退货数量")
    private BigDecimal returnQty;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
