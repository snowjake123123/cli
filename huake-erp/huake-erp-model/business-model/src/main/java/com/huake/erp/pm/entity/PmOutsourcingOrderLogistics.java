package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 委外订单物流信息表
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_order_logistics")
@ApiModel(value = "PmOutsourcingOrderLogistics对象", description = "委外订单物流信息表")
public class PmOutsourcingOrderLogistics implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "logistics_id", type = IdType.ASSIGN_ID)
    private Long logisticsId;

    /**
    * 委外订单id
    */
    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

    /**
    * 收件单位
    */
    @ApiModelProperty(value = "收件单位")
    private String receiveUnit;

    /**
    * 收货地址
    */
    @ApiModelProperty(value = "收货地址")
    private String receiveAddress;

    /**
    * 收件人姓名
    */
    @ApiModelProperty(value = "收件人姓名")
    private String receiveName;

    /**
    * 联系电话
    */
    @ApiModelProperty(value = "联系电话")
    private String contactNumber;

    /**
    * 邮政编码
    */
    @ApiModelProperty(value = "邮政编码")
    private String postcode;


}
