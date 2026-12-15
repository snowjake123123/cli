package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 客户收件地址表(CrmConsigneeAddress)实体类
 *
 * @author kimi
 * @since 2022-11-28
 */
@Setter
@Getter
@TableName(value = "crm_consignee_address")
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmConsigneeAddress", description = "客户收件地址表实体类")
public class CrmConsigneeAddress extends BaseModel {
    private static final long serialVersionUID = 956780114096254545L;
    /**
     * 收件地址id
     */
    @TableId(value = "address_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("收件地址id")
    private Long addressId;
    /**
     * 客户id
     */
    @TableField(value = "customer_id")
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 地址类型
     */
    @TableField(value = "address_type")
    @ApiModelProperty("地址类型")
    private String addressType;
    /**
     * 联系人姓名
     */
    @TableField(value = "contact_name")
    @ApiModelProperty("联系人姓名")
    private String contactName;
    /**
     * 固定电话
     */
    @TableField(value = "telephone")
    @ApiModelProperty("固定电话")
    private String telephone;
    /**
     * 移动电话
     */
    @TableField(value = "mobile_phone")
    @ApiModelProperty("移动电话")
    private String mobilePhone;
    /**
     * 详细地址
     */
    @TableField(value = "detail_address")
    @ApiModelProperty("详细地址")
    private String detailAddress;
    /**
     * 唛头
     */
    @TableField(value = "shipping_mark")
    @ApiModelProperty("唛头")
    private String shippingMark;
    /**
     * 邮政编码
     */
    @TableField(value = "post_code")
    @ApiModelProperty("邮政编码")
    private String postCode;
    /**
     * 禁用标志 0启用 1禁用
     */
    @ApiModelProperty("禁用标志 0启用 1禁用")
    private Integer addressStatus;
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


}

