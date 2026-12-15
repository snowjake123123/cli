package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 销项发票历史数据迁移-结果统计
 *
 * @author jiangzc
 * @since 2026-09-19
 */
@Setter
@Getter
@ApiModel(value = "FmsOutputInvoiceMigrationRespVo", description = "销项发票历史数据迁移-结果统计")
public class FmsOutputInvoiceMigrationRespVo {

    @ApiModelProperty("备份表待迁移旧发票总数（不含逻辑删除）")
    private Integer bakTotal;

    @ApiModelProperty("按迁移规则预计生成的销项发票总数（内销订单维度，= 本次已迁移 + 幂等跳过，含已迁移）")
    private Integer expectCount;

    @ApiModelProperty("新主表插入条数")
    private Integer migratedCount;

    @ApiModelProperty("幂等跳过的源单数（新表已存在迁移记录）")
    private Integer skippedCount;

    @ApiModelProperty("无有效开票申请关联单据的历史发票数（无法定位内销订单，未迁移）")
    private Integer noRelCount;

    @ApiModelProperty("开票申请关联中间表插入条数")
    private Integer relApplyCount;

    @ApiModelProperty("源单卡片插入条数")
    private Integer relCardCount;

    @ApiModelProperty("卡片产品插入条数")
    private Integer relCardProductCount;

    @ApiModelProperty("卡片费用插入条数")
    private Integer relCardCostCount;

    @ApiModelProperty("开票明细卡片插入条数")
    private Integer invoiceCardCount;

    @ApiModelProperty("开票明细行插入条数")
    private Integer invoiceCardDetailCount;

    @ApiModelProperty("异常明细（bill_code + 原因），不影响整体迁移，仅提示人工核对")
    private List<String> warnings;
}
