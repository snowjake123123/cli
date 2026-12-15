package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 报关合同交易信息(WmsDeclarationContractTrade)实体类
 *
 * @author jiangzc
 * @since 2023-05-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_declaration_contract_trade")
@ApiModel(value = "WmsDeclarationContractTrade", description = "报关合同交易信息-实体类")
public class WmsDeclarationContractTrade implements Serializable {
    @Serial
    private static final long serialVersionUID = -7994855778499063862L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTrade.id}")
    private Long id;
    /**
     * 合同id
     */
    @ApiModelProperty("合同id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTrade.contractId}")
    private Long contractId;
    /**
     * 贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF
     */
    @ApiModelProperty("贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTrade.tradeTerm}")
    private Integer tradeTerm;
    /**
     * 贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易
     */
    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易 4:跨境电商B2B直接出口")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTrade.formCommerce}")
    private Integer formCommerce;
    /**
     * 贸易性质 0:自营出口 1: 代理出口
     */
    @ApiModelProperty("贸易性质 0:自营出口 1: 代理出口")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTrade.natureTrade}")
    private Integer natureTrade;
    /**
     * 订单条款id
     */
    @ApiModelProperty("订单条款id")
    private Long clauseId;
    /**
     * 订单条款名称
     */
    @ApiModelProperty("订单条款名称")
    private String clauseName;
    /**
     * 条款内容
     */
    @ApiModelProperty("条款内容")
    private String clauseContent;
    /**
     * 补充条款内容
     */
    @ApiModelProperty("补充条款内容")
    private String replenishClauseContent;

    /**
     * 补充条款内容 (报关单额外数据)
     */
    @ApiModelProperty("保费")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal premium;

    /**
     * 补充条款内容 (报关单额外数据)
     */
    @ApiModelProperty("运费")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal freight;

    /**
     * 补充条款内容 (报关单额外数据)
     */
    @ApiModelProperty("杂费")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal incidentals;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}
