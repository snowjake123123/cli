package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户分布统计表
 *
 * @author xiaokang
 * @since 2023-10-18
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "CustomerAreaDistributionVo", description = "客户分布统计表")
public class CustomerAreaDistributionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3025020560398265993L;

    @ApiModelProperty("区域id")
    private Long areaId;

    @ApiModelProperty("区域名称")
    private String areaName;

    @ApiModelProperty("所有客户数量")
    private Integer allCount = 0;

    @ApiModelProperty("成交客户数量")
    private Integer dealCount = 0;

    /**
     * @author xiaokang
     * @since 2023-10-18
     */
    public CustomerAreaDistributionVo(Long areaId, String areaName) {
        this.areaId = areaId;
        this.areaName = areaName;
    }
}
