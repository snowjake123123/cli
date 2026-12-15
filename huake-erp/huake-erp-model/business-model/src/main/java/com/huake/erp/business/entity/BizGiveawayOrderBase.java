package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 赠品订单基础信息表(BizGiveawayOrderBase)实体类
 *
 * @author jiangzc
 * @since 2023-09-18
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_giveaway_order_base")
@ApiModel(value = "BizGiveawayOrderBase", description = "赠品订单基础信息表-实体类")
public class BizGiveawayOrderBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = -98958499556684819L;
    /**
     * 主键id
     */
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long orderId;
    /**
     * 编码规则
     */
    @ApiModelProperty("编码规则")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    /**
     * 单据状态; 1未完成 2执行中 3已完成 4已作废
     */
    @ApiModelProperty("单据状态; 1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer flowStatus;
    /**
     * 流程id
     */
    @ApiModelProperty("流程id")
    private Long instanceId;
    /**
     * 销售类型
     */
    @ApiModelProperty("销售类型")
    private Integer saleType;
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
     * 客户联系人
     */
    @ApiModelProperty("客户联系人")
    private Long customerUserId;
    /**
     * 联系人
     */
    @ApiModelProperty("联系人")
    private String customerUser;
    /**
     * 联系电话
     */
    @ApiModelProperty("联系电话")
    private String customerNumber;
    /**
     * 国家id
     */
    @ApiModelProperty("国家id")
    private Long countryId;
    /**
     * 国家名称
     */
    @ApiModelProperty("国家名称")
    private String countryName;
    /**
     * 主单id
     */
    @ApiModelProperty("主单id")
    private Long saleOrderId;
    /**
     * 主单编号
     */
    @ApiModelProperty("主单编号")
    private String saleOrderCode;
    /**
     * 主单类型
     */
    @ApiModelProperty("主单类型")
    private Integer saleOrderType;
    /**
     * 交货日期
     */
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;
    /**
     * 唛头是否可以修改
     */
    @ApiModelProperty(value = "唛头是否可以修改", hidden = true)
    @TableField(value = "is_mark_modify")
    private Boolean markModify;
    /**
     * 运输方案是否可以修改
     */
    @ApiModelProperty(value = "运输方案是否可以修改", hidden = true)
    @TableField(value = "is_trans_plan_modify")
    private Boolean transPlanModify;
    /**
     * 币别id
     */
    @ApiModelProperty("币别id")
    private Long currencyTypeId;
    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currencyType;
    /**
     * 订单备注
     */
    @ApiModelProperty("订单备注")
    private String remark;
    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 主单收款状态: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty("主单收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer saleOrderReceiptStatus;
    /**
     * 入库状态: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty("入库状态: 0 未入库 1 部分入库 2 已入库")
    private Integer warehousingStatus;
    /**
     * 出运状态 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty("出运状态 0 未出运 1 部分出运  2 已出运")
    private Integer shipmentStatus;

    /**
     * 是否含税;0否 1 是
     */
    @ApiModelProperty(name = "是否含税", notes = "0否 1 是")
    private Boolean isTax;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date shipmentDate;
}
