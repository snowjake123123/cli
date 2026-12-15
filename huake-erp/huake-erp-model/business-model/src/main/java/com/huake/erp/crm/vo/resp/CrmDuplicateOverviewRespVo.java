package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 重复客户概览统计
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@ApiModel(value = "CrmDuplicateOverviewRespVo", description = "重复客户概览统计")
public class CrmDuplicateOverviewRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("上次扫描时间")
    private String lastScanTime;

    @ApiModelProperty("重复客户组数")
    private Integer totalGroups;

    @ApiModelProperty("高风险组数（客户数>=4）")
    private Integer highRiskCount;

    @ApiModelProperty("中风险组数（客户数=3）")
    private Integer mediumRiskCount;

    @ApiModelProperty("重复客户总数")
    private Integer totalCustomers;

    @ApiModelProperty("私海客户数")
    private Integer privateSeaCount;

    @ApiModelProperty("私海客户占比（百分比，如50）")
    private Integer privateSeaPercent;

    @ApiModelProperty("公海客户数")
    private Integer publicSeaCount;

    @ApiModelProperty("公海客户占比（百分比，如50）")
    private Integer publicSeaPercent;

    @ApiModelProperty("合并客户数（总数）")
    private Long mergeCount;

    @ApiModelProperty("合并客户数（本月）")
    private Long mergeCountMonth;

    @ApiModelProperty("合并客户数（上月）")
    private Long mergeCountLastMonth;

    @ApiModelProperty("高频重复项Top3")
    private List<TopDuplicateItem> topItems;

    @Getter
    @Setter
    public static class TopDuplicateItem implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("冲突字段名称")
        private String fieldName;

        @ApiModelProperty("该字段类型的重复客户累加总数")
        private Integer groupCount;
    }
}
