package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 是否可以编辑数据返回
 *
 * @author heyangyang
 * @since 2023-11-09
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "CrmUserCustomerThresholdEditVo", description = "库容是否可以编辑数据返回")
public class CrmUserCustomerThresholdEditVo implements Serializable {

    /**
     * 已成交客户
     */
    @ApiModelProperty("已成交客户库容是否开启")
    private Boolean transactionSetting;

    /**
     * 未成交客户
     */
    @ApiModelProperty("未成交客户库容是否开启")
    private Boolean uncompletedSetting;

    /**
     * 私海客户
     */
    @ApiModelProperty("私海客户库容是否开启")
    private Boolean customerFileSetting;

}
