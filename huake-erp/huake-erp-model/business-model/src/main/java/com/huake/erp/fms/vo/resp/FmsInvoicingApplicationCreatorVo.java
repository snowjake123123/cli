package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 制单人以及源制单人返回数据
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@ApiModel(value = "FmsInvoicingApplicationCreatorVo", description = "制单人以及源制单人返回数据")
public class FmsInvoicingApplicationCreatorVo implements Serializable {

    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String createName;

}
