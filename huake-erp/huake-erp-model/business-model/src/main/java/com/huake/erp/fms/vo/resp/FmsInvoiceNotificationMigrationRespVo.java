package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 开票通知单历史数据迁移结果
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoiceNotificationMigrationRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("老库待迁移开票通知单数量")
    private Integer bakTotal;

    @ApiModelProperty("实际读取的备份表名（自动发现，含结构代次说明）")
    private String bakTableName;

    @ApiModelProperty("本次实际迁移数量")
    private Integer migratedCount;

    @ApiModelProperty("幂等跳过数量（已迁移过）")
    private Integer skippedCount;

    @ApiModelProperty("关联订单卡片数")
    private Integer relCardCount;

    @ApiModelProperty("卡片产品快照行数")
    private Integer relCardProductCount;

    @ApiModelProperty("卡片费用快照行数")
    private Integer relCardCostCount;

    @ApiModelProperty("开票明细卡片数")
    private Integer invoiceCardCount;

    @ApiModelProperty("开票明细行数")
    private Integer invoiceCardDetailCount;

    @ApiModelProperty("源单缺失的卡片数（采购订单不存在）")
    private Integer missingSourceCount;

    @ApiModelProperty("差异/警告清单（V3 头行勾稽、V5 供应商、V6 源单存在性等）")
    private List<String> warnings = new ArrayList<>();
}
