package com.huake.erp.wms.vo.req;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 修改报关合同交易信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("修改报关合同交易信息入参对象")
public class WmsDeclarationContractTradeUpdateVo {

    private static final long serialVersionUID = -31777987177745994L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTradeUpdateVo.id}")
    private Long id;
    /**
     * 合同id
     */
    @ApiModelProperty("合同id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTradeUpdateVo.contractId}")
    private Long contractId;
    /**
     * 贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF
     */
    @ApiModelProperty("贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTradeUpdateVo.tradeTerm}")
    private Integer tradeTerm;
    /**
     * 贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易
     */
    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTradeUpdateVo.formCommerce}")
    private Integer formCommerce;
    /**
     * 贸易性质 0:自营出口 1: 代理出口
     */
    @ApiModelProperty("贸易性质 0:自营出口 1: 代理出口")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationContractTradeUpdateVo.natureTrade}")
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
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}
