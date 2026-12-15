package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 出库展示成本实际改价及历史差异基线审计。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Getter
@Setter
@TableName(value = "wms_outbound_cost_adjustment")
public class WmsOutboundCostAdjustment {

    /**
     * 审计主键。
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 审计编号，基于稳定业务身份，不是业务单编号。
     */
    private String adjustmentNo;

    /**
     * 稳定业务幂等键。
     */
    private String idempotencyKey;

    /**
     * 原销售出库单据类型。
     */
    private Integer outboundBillType;

    /**
     * 原出库单主键。
     */
    private Long outboundBillId;

    /**
     * 原出库产品行主键；整单同 SKU 聚合基线为 NULL，不归因到任意成员。
     */
    private Long outboundBillLineId;

    /**
     * 原出库 SKU 行主键；整单同 SKU 聚合基线为 NULL，成员保存在来源证据。
     */
    private Long outboundSkuLineId;

    /**
     * 产品身份。
     */
    private Long pdId;

    /**
     * SKU 产品身份。
     */
    private Long skuPdId;

    /**
     * 数量属性：0 正常，1 赠品，2 整单同 SKU 聚合（含正常和赠品，不分摊）。
     */
    private Integer quantityType;

    /**
     * 审计类型：0 真实人工改价，1 退货冲回，2 退货追调，3 历史差异基线。
     */
    private Integer adjustmentType;

    /**
     * 该数量属性对应的业务数量；属性2为完整单同SKU总量。
     */
    private BigDecimal quantity;

    /**
     * 可证的系统成本方法：0 MWAM，1 FIFO；未知为 NULL。
     */
    private Integer costMethod;

    /**
     * 有证据的系统单位成本，未知为 NULL；历史基线可为 OBD 聚合均价。
     */
    private BigDecimal systemUnitCost;

    /**
     * 有证据的系统金额，未知为 NULL；具体来源由 sourceEvidence 标识。
     */
    private BigDecimal systemAmount;

    /**
     * 实际改价前的展示单价；历史前价未证为 NULL。
     */
    private BigDecimal beforeReportUnitCost;

    /**
     * 实际改价前的展示金额；历史前额未证为 NULL。
     */
    private BigDecimal beforeReportAmount;

    /**
     * 实际改价后的展示单价，历史基线为业务保存值；聚合基线不推测单价，为 NULL。
     */
    private BigDecimal afterReportUnitCost;

    /**
     * 实际改价后的展示金额，历史基线为业务保存值；聚合基线为完整成员已知金额合计。
     */
    private BigDecimal afterReportAmount;

    /**
     * 实际改价后额减前额；历史基线没有实际操作前像，为 NULL。
     */
    private BigDecimal adjustmentAmount;

    /**
     * 已证明同币种的展示金额减 OBD 基线金额；币种或分摊未证为 NULL。
     */
    private BigDecimal baselineDifferenceAmount;

    /**
     * 可证明的成本展示币种；未证为 NULL，不取销售单头币种兜底。
     */
    private String currency;

    /**
     * 来源操作人；历史取单头 update_by，-1 原样保留。
     */
    private Long sourceModifiedBy;

    /**
     * 完整来源证据的规范化 SHA-256 摘要。
     */
    private String sourceDigest;

    /**
     * 含真实原文、完整身份、来源依据及缺证标记的 JSON。
     */
    private String sourceEvidence;

    /**
     * 退货相关原人工审计主键；无关联为 0。
     */
    private Long originalAdjustmentId;

    /**
     * 退货单据类型，无关联为 0。
     */
    private Integer returnBillType;

    /**
     * 退货单主键，无关联为 0。
     */
    private Long returnBillId;

    /**
     * 退货产品行主键，无关联为 0。
     */
    private Long returnBillLineId;

    /**
     * 业务生效时间；历史取提交时间，空才取最后更新时间。
     */
    private LocalDateTime effectiveAt;

    /**
     * 审计原因，不将历史差异基线解释为已恢复的人工事件。
     */
    private String adjustmentReason;

    /**
     * 审计行技术版本。
     */
    private Long version;

    /**
     * 删除标志：0 有效，1 删除。
     */
    private Integer deleteFlag;

    /**
     * 实际补写或操作审计的创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 实际写入审计的操作人。
     */
    private Long createBy;

    /**
     * 实际写入审计的操作人，不冒充历史改价人。
     */
    private Long updateBy;

    /**
     * 实际审计落库时间。
     */
    private LocalDateTime updateTime;

    /**
     * 所属组织。
     */
    private Long orgId;

    /**
     * 所属租户。
     */
    private Long tenantId;
}
