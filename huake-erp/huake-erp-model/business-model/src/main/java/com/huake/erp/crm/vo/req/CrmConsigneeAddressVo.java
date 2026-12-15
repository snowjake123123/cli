package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.validation.InsertGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 客户收件地址新增视图(CrmConsigneeAddressVo)实体类
 *
 * @author kimi
 * @since 2022-11-28
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CrmConsigneeAddressVo", description = "CrmConsigneeAddressVo对象")
public class CrmConsigneeAddressVo {
    /**
     * 收件地址id
     */
    @ApiModelProperty("收件地址id,更新必填，新增不需要填")
    private Long addressId;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id,新增必填，不可修改")
    @NotNull(message = "{NotNull.CrmConsigneeAddressVo.customerId}")
    private Long customerId;
    /**
     * 地址类型值
     * 默认为空，0为客户地址；1为国内货代；2为国内仓储；3为客户代理人
     */
    @ApiModelProperty("地址类型值，取值接口：/dict/data/type/crm_consignee_address_type")
    @NotBlank(message = "{NotBlank.CrmConsigneeAddressVo.addressType}")
    private String addressType;
    /**
     * 联系人姓名
     */
    @ApiModelProperty("联系人姓名")
    @NotBlank(message = "{NotBlank.CrmConsigneeAddressVo.contactName}")
    @Size(max = 50, message = "{Size.CrmConsigneeAddressVo.contactName}")
    private String contactName;
    /**
     * 固定电话
     */
    @Size(max = 50, message = "{Size.CrmConsigneeAddressVo.telephone}")
    @ApiModelProperty("固定电话")
    private String telephone;
    /**
     * 移动电话
     */
    @ApiModelProperty("移动电话")
    @Size(max = 50, message = "{Size.CrmConsigneeAddressVo.mobilePhone}")
    @NotBlank(message = "{NotBlank.CrmConsigneeAddressVo.mobilePhone}")
    private String mobilePhone;
    /**
     * 详细地址
     */
    @ApiModelProperty("详细地址，新增必填，不可修改")
    @NotBlank(groups = {InsertGroup.class}, message = "{NotBlank.CrmConsigneeAddressVo.detailAddress}")
    @Size(groups = {InsertGroup.class}, max = 500, message = "{Size.CrmConsigneeAddressVo.detailAddress}")
    private String detailAddress;
    /**
     * 唛头
     */
    @ApiModelProperty("收件地址")
    @Size(max = 500, message = "{Size.CrmConsigneeAddressVo.shippingMark}")
    private String shippingMark;
    /**
     * 邮政编码
     */
    @ApiModelProperty("邮政编码")
    @Size(max = 30, message = "{Size.CrmConsigneeAddressVo.postCode}")
    private String postCode;
    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer isDefault;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @Size(max = 255, message = "{Size.CrmConsigneeAddressVo.remarks}")
    private String remarks;
    /**
     * 禁用标志 0启用 1禁用
     */
    @ApiModelProperty("禁用标志 0启用 1禁用")
    private Integer addressStatus;
}

