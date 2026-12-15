package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 出库单基础信息表(WmsOutboundDeliveryBase)实体类
 *
 * @author sunxk
 * @since 2023-05-04
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_outbound_delivery_base")
@ApiModel(value = "WmsOutboundDeliveryBase", description = "出库单基础信息表")
public class WmsOutboundDeliveryBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = 634722868655549872L;

    @ApiModelProperty("出库单id")
    @TableId
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("订单类型")
    private Integer orderType;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("单据状态 1未出库 3已出库 5已作废")
    private Integer billStatus;

    @ApiModelProperty(value = "订单作废状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("计划出运日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date planShippingDate;

    @ApiModelProperty("实际出运日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date actualShippingDate;

    @ApiModelProperty("发件人id")
    private Long addresserId;

    @ApiModelProperty("发件人姓名")
    private String addresserName;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "审核流程id")
    @NotNull(message = "{NotNull.WmsOutboundDeliveryBase.instanceId}")
    private Long instanceId;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @ApiModelProperty(name = "收款状态")
    @TableField(exist = false)
    private Integer collectionStatus;

    /**
     * 销售订单编号
     */
    @ApiModelProperty("销售订单编号")
    private String saleCode;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("报关单证状态 0 : - ， 1 未完成， 3已完成")
    private Integer documentStatus;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty("跟单员名称")
    @TableField(exist = false)
    private String followerName;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

}
