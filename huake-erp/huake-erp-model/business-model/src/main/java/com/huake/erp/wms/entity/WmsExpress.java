package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 快递信息表(WmsExpress)实体类
 *
 * @author sunxk
 * @since 2023-05-30
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_express")
@ApiModel(value = "WmsExpress", description = "快递信息表")
public class WmsExpress extends BaseModel {

    @Serial
    private static final long serialVersionUID = 590573137712993944L;


    @ApiModelProperty("主键id")
    @TableId
    private Long expressId;

    @ApiModelProperty("快递运输单id")
    private Long transId;

    @ApiModelProperty("承运商id")
    private Long carrierId;

    @ApiModelProperty("承运商名称")
    private String carrierName;

    @ApiModelProperty("物流单号")
    private String logisticsNo;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人名称")
    private String contactName;

    @ApiModelProperty("联系人电话")
    private String contactNum;

    @ApiModelProperty("寄件人id")
    private Long senderId;

    @ApiModelProperty("寄件人名称")
    private String senderName;

    @ApiModelProperty("寄件人联系电话")
    private String senderPhone;

    @ApiModelProperty("收件人名称")
    private String receiverName;

    @ApiModelProperty("收件人联系电话")
    private String receiverPhone;

    @ApiModelProperty("收件人地址")
    private String receiverAddress;

    @ApiModelProperty("快递费用")
    private BigDecimal expressCost = BigDecimal.ZERO;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("寄件人详情")
    private String senderRemarks;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    @ApiModelProperty("物理删除")
    private Integer deleteFlag;


}

