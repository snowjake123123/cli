package com.huake.erp.chat.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Getter
@Setter
public class PrimaryAssociatedCustomerInfo implements Serializable {
    /**
     * 客户名称
     */
    @ApiModelProperty("客户Id")
    private Long customerId;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    /**
     * 客户位置：私海 / 公海 / 静默 / 黑名单
     */
    @ApiModelProperty("客户状态：0:常规状态 1:公海池 2:客户池 3:黑名单")
    private Integer customerLocation;

    /**
     * 成交状态（如：已成交、未成交、跟进中等，具体值由业务定义）
     */
    @ApiModelProperty("成交状态（如：已成交、未成交、跟进中等，具体值由业务定义）")
    private String dealStatus;

    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;

    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    private String customerShortName;

    /**
     * 分管人
     */
    @ApiModelProperty("分管人姓名")
    private String managerNameStr;

    /**
     * 所属部门
     */
    @ApiModelProperty("所属部门")
    private String department;

    /**
     * 国家
     */
    @ApiModelProperty("国家")
    private String countryCnName;

}
