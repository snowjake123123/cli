package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 客户收件地址展示视图(CrmConsigneeAddressPageVo)实体类
 *
 * @author kimi
 * @since 2022-11-28
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmConsigneeAddressPageVo", description = "CrmConsigneeAddressPageVo对象")
public class CrmConsigneeAddressPageVo extends BaseVo {
    /**
     * 收件地址id
     */
    @ApiModelProperty("收件地址id")
    private Long addressId;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 地址类型详细
     */
    @ApiModelProperty("地址类型详细")
    private String addressTypeDetail;
    /**
     * 地址类型
     * 默认为空，0为客户地址；1为国内货代；2为国内仓储；3为客户代理人
     */
    @ApiModelProperty("地址类型")
    private String addressType;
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
    @ApiModelProperty("移动电话")
    private String mobilePhone;
    /**
     * 详细地址
     */
    @ApiModelProperty("详细地址")
    private String detailAddress;
    /**
     * 唛头
     */
    @ApiModelProperty("收件地址")
    private String shippingMark;
    /**
     * 邮政编码
     */
    @ApiModelProperty("邮政编码")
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
    private String remarks;
    /**
     * 禁用标志 0启用 1禁用
     */
    @ApiModelProperty("禁用标志 0启用 1禁用")
    private Integer addressStatus;
}

