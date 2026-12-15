package com.huake.erp.wms.entity;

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

import java.util.Date;

/**
 * 退货出库单-基础信息(WmsReturnOutboundDelivery)实体类
 *
 * @author lwk
 * @date 2025/10/14
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_return_outbound_delivery")
@ApiModel(value = "WmsReturnOutboundDelivery", description = "退货出库单-基础信息")
public class WmsReturnOutboundDelivery extends BaseModel {

    @ApiModelProperty(value = "主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long billId;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态 -1 冻结中 1 未出库 2 执行中 3 已出库 5 已作废")
    private Integer billStatus;

    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private Integer flowStatus;

    @ApiModelProperty(value = "冻结状态 0未冻结，1冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "业务类型 42采购退货单,43生产退货单,委外退货")
    private Integer businessType;

    @ApiModelProperty(value = "销售订单类型：12-内销订单, 13-出口订单")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单制单人id")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售源制单人名称")
    private String saleCreateName;

    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单类型：42采购退货单,43生产退货单,委外退货")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源制单人id")
    private Long sourceOrderPreparedBy;

    @ApiModelProperty(value = "源制单人")
    private String sourceOrderPreparedName;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "制单人")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    @TableField(exist = false)
    private String cooperationName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty("实际出运日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date actualShippingDate;
}
