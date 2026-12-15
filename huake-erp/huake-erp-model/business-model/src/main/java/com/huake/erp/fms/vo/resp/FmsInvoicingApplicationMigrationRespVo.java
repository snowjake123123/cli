package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 开票申请单历史数据迁移结果
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoicingApplicationMigrationRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("老库待迁移开票申请单数量")
    private Integer bakTotal;

    @ApiModelProperty("实际读取的备份表名（自动发现）")
    private String bakTableName;

    @ApiModelProperty("本次实际迁移数量")
    private Integer migratedCount;

    @ApiModelProperty("幂等跳过数量（已迁移过）")
    private Integer skippedCount;

    @ApiModelProperty("关联订单卡片数")
    private Integer relationCardCount;

    @ApiModelProperty("卡片产品快照行数")
    private Integer cardProductCount;

    @ApiModelProperty("卡片费用快照行数")
    private Integer cardCostCount;

    @ApiModelProperty("客户编码未匹配到客户主数据的数量（V5，进差异清单）")
    private Integer customerMismatchCount;

    @ApiModelProperty("源单缺失的卡片数（V7，进差异清单）")
    private Integer missingSourceCount;

    @ApiModelProperty("差异/警告清单（V3 头行勾稽、V5 客户匹配、V7 源单存在性等）")
    private List<String> warnings = new ArrayList<>();
}
