package com.huake.erp.crm.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 客户分布统计表
 *
 * @author lw
 * @since 2025-04-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmDistributionStatisticVo", description = "客户分布统计表")
public class CrmDistributionStatisticVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 302739291091190107L;

    @ApiModelProperty("区域id")
    @ExcelIgnore
    private Long areaId;

    @ApiModelProperty("区域名称")
    private String areaName;

    @ApiModelProperty("客户数")
    private Long customerNumber;

    @ApiModelProperty("客户数占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal customerNumberPercent;

}
