package com.huake.erp.crm.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 订单获取默认客户地址
 *
 * @author heyangyang
 * @since 2023-05-25
 */
@Getter
@Setter
@ApiModel(value = "CrmConsigneeOrderAddressVo", description = "CCrmConsigneeOrderAddressVo对象")
public class CrmConsigneeOrderAddressVo implements Serializable {

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("收件单位")
    private String shippingMark;
    /**
     * 联系人姓名
     */
    @TableField(value = "contact_name")
    @ApiModelProperty("联系人姓名")
    private String contactName;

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
     * 邮政编码
     */
    @TableField(value = "post_code")
    @ApiModelProperty("邮政编码")
    private String postCode;

    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer isDefault;
    /**
     * 地址类型值
     * 默认为空，0为客户地址；1为国内货代；2为国内仓储；3为客户代理人
     */
    @ApiModelProperty("地址类型值，取值接口：/dict/data/type/crm_consignee_address_type")
    @NotBlank(message = "{NotBlank.CrmConsigneeOrderAddressVo.addressType}")
    private String addressType;
}
