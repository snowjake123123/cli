package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 客户基础信息获取
 *
 * @author heyangyang
 * @since 2024-02-01
 */

@Setter
@Getter
@ToString
@ApiModel(value = "CrmCustomerBaseAppRespVo", description = "客户基础信息获取")
public class CrmCustomerBaseAppRespVo implements Serializable {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    /**
     * 客户等级
     */
    @ApiModelProperty("客户等级")
    private String customerLevel;

    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    private String customerShortName;

    /**
     * 成交状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态 取接口匹配值")
    private String dealStatus;

    /**
     * 跟进状态 (字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态")
    private String traceStatus;

    /**
     * 跟进状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    /**
     * 成交状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态名称")
    private String dealStatusName;

    /**
     * 国家名称
     */
    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    private String starLevelName;
}
