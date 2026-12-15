package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 进项发票历史数据迁移-结果统计
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Setter
@Getter
@ApiModel(value = "FmsInputInvoiceMigrationRespVo", description = "进项发票历史数据迁移-结果统计")
public class FmsInputInvoiceMigrationRespVo {

    @ApiModelProperty("备份表待迁移旧发票总数（不含逻辑删除）")
    private Integer bakTotal;

    @ApiModelProperty("按迁移规则预计生成的进项发票总数（源单维度，= 本次已迁移 + 幂等跳过，含已迁移）")
    private Integer expectCount;

    @ApiModelProperty("新主表插入条数（1:N 拆单后可能大于迁移数）")
    private Integer migratedCount;

    @ApiModelProperty("幂等跳过的旧发票数（新表已存在同 id 记录）")
    private Integer skippedCount;

    @ApiModelProperty("关联单行为 1 条的旧发票数")
    private Integer singleRelCount;

    @ApiModelProperty("关联单行为多条（1:N）被拆单的旧发票数")
    private Integer multiRelCount;

    @ApiModelProperty("关联行为 0 条的旧发票数")
    private Integer noRelCount;

    @ApiModelProperty("主表 rel_order_id 与关联行对不上的旧发票数")
    private Integer relMismatchCount;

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
