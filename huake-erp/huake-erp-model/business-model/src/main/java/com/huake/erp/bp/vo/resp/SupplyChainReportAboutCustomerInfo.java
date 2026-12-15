package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2023-12-14
 */
@Setter
@Getter
@ToString
@ApiModel("供应链运维统计报表")
public class SupplyChainReportAboutCustomerInfo {

    @ApiModelProperty(name = "跟进记录id")
    private String followUpId;

    @ApiModelProperty(name = "跟进记录名称")
    private String followUpName;

    @ApiModelProperty(name = "记录数")
    private Integer followUpNum;

}
