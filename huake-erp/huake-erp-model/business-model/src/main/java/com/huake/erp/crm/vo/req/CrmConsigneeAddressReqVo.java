package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;

/**
 * 客户收件地址搜索筛选条件视图(CrmConsigneeAddressPageVo)筛选条件
 *
 * @author kimi
 * @since 2022-11-28
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmConsigneeAddressReqVo", description = "CrmConsigneeAddressReqVo对象")
public class CrmConsigneeAddressReqVo extends PageVO {
    /**
     * 联系人姓名
     */
    @ApiModelProperty("联系人姓名")
    private String contactName;
    /**
     * 固定电话
     */
    @ApiModelProperty("固定电话")
    private String telephone;
    /**
     * 移动电话
     */
    @NotBlank(message = "{NotBlank.CrmConsigneeAddressReqVo.mobilePhone}")
    private String mobilePhone;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;
    /**
     * 禁用标志 0启用 1禁用
     */
    @ApiModelProperty("禁用标志 0启用 1禁用")
    private Integer addressStatus;
}

