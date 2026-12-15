package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单相关物流信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购订单相关物流信息实体类")
@TableName("biz_purchase_order_logistics")
public class BizPurchaseOrderLogistics implements Serializable {
    @Serial
    private static final long serialVersionUID = -8630485463629897647L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("purchase_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @TableField("receive_unit")
    @ApiModelProperty("收件单位")
    private String receiveUnit;

    @TableField("receive_address")
    @ApiModelProperty("收货地址")
    private String receiveAddress;

    @TableField("receive_name")
    @ApiModelProperty("收件人姓名")
    private String receiveName;

    @TableField("contact_number")
    @ApiModelProperty("联系电话")
    private String contactNumber;

    @TableField("postcode")
    @ApiModelProperty("邮政编码")
    private String postcode;

    @TableField(exist = false)
    @ApiModelProperty("正唛图片地址")
    private BizFileResp frontMarkFilePath;

    @TableField("front_mark_description")
    @ApiModelProperty("正唛描述")
    private String frontMarkDescription;

    @TableField(exist = false)
    @ApiModelProperty("侧唛图片地址")
    private BizFileResp sideMarkFilePath;

    @TableField("side_mark_description")
    @ApiModelProperty("侧唛描述")
    private String sideMarkDescription;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

}
