package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 销售退货SKU选择的原实际出库批次。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@TableName("biz_sale_return_product_batch")
public class BizSaleReturnProductBatch {

    /**
     * 主键。
     */
    @ApiModelProperty(value = "主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 销售退货单ID。
     */
    @ApiModelProperty(value = "销售退货单ID")
    private Long billId;

    /**
     * 销售退货SKU行ID。
     */
    @ApiModelProperty(value = "销售退货SKU行ID")
    private Long billProductSkuId;

    /**
     * WMS可退实物批次稳定键，保存批次选择时以此键与WMS实时候选对齐。
     */
    @ApiModelProperty(value = "WMS可退实物批次稳定键")
    private String returnableBatchKey;

    /**
     * 历史兼容：原出库来源单据类型，V2新单不维护。
     */
    @ApiModelProperty(value = "历史兼容：原出库来源单据类型，V2新单不维护")
    private Integer sourceOutboundBillType;

    /**
     * 历史兼容：原出库来源单据ID，V2新单不维护。
     */
    @ApiModelProperty(value = "历史兼容：原出库来源单据ID，V2新单不维护")
    private Long sourceOutboundBillId;

    /**
     * 历史兼容：原出库来源单据编号，V2新单不维护。
     */
    @ApiModelProperty(value = "历史兼容：原出库来源单据编号，V2新单不维护")
    private String sourceOutboundBillCode;

    /**
     * 历史兼容：原出库来源产品行ID，V2新单不维护。
     */
    @ApiModelProperty(value = "历史兼容：原出库来源产品行ID，V2新单不维护")
    private Long sourceOutboundLineId;

    /**
     * 产品ID（退货产品行对应产品）。
     */
    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    /**
     * SKU产品ID（退货SKU行对应SKU产品）。
     */
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    /**
     * 来源系统批次号，WMS按入库来源生成的系统批次号。
     */
    @ApiModelProperty(value = "来源系统批次号，WMS按入库来源生成的系统批次号")
    private String sourceSystemBatchNo;

    /**
     * 来源系统批次类型: 1 采购 2 生产 3 委外 4 其他 5 期初 6 退货。
     */
    @ApiModelProperty(value = "来源系统批次类型: 1 采购 2 生产 3 委外 4 其他 5 期初 6 退货")
    private Integer sourceSystemBatchType;

    /**
     * 来源外部批次号，入库时业务方提供的外部批次标识。
     */
    @ApiModelProperty(value = "来源外部批次号，入库时业务方提供的外部批次标识")
    private String sourceExternalBatchNo;

    /**
     * 来源批次生产日期。
     */
    @ApiModelProperty(value = "来源批次生产日期")
    private LocalDate productionDate;

    /**
     * 来源批次到期日期。
     */
    @ApiModelProperty(value = "来源批次到期日期")
    private LocalDate expiryDate;

    /**
     * 本单该批次退货数量。
     */
    @ApiModelProperty(value = "本单该批次退货数量")
    private BigDecimal returnQuantity;

    /**
     * 可退数量快照，保存批次选择时的WMS实时可退数量（净实际出库数量-累计已退数量），
     * 已完成、执行中单据详情回显直接使用，未完成单据由服务端按WMS实时出库事实覆盖。
     */
    @ApiModelProperty(value = "可退数量快照，保存批次选择时的WMS实时可退数量")
    private BigDecimal returnableQuantity;

    /**
     * 组织id。
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户id。
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    /**
     * 删除标志: false未删除 true已删除。
     */
    @ApiModelProperty(value = "删除标志: false未删除 true已删除")
    private Boolean deleteFlag;

    /**
     * 乐观锁版本号。
     */
    @ApiModelProperty(value = "乐观锁版本号")
    private Long version;

    /**
     * 创建人。
     */
    @ApiModelProperty(value = "创建人")
    private Long createBy;

    /**
     * 创建时间。
     */
    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    /**
     * 更新人。
     */
    @ApiModelProperty(value = "更新人")
    private Long updateBy;

    /**
     * 更新时间。
     */
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}
