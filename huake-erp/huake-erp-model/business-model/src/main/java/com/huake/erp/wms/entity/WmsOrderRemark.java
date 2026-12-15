package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务-订单备注传递表(WmsOrderRemark)
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Data
@TableName(value = "wms_order_remark")
@ApiModel(value = "WmsOrderRemark", description = "业务-订单备注传递表")
public class WmsOrderRemark implements Serializable {

    @Serial
    private static final long serialVersionUID = -63914916193322643L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "备注订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;

    @ApiModelProperty(value = "备注传递订单id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long orderRemarkId;

    @ApiModelProperty(value = "备注传递订单编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String orderRemarkCode;

    @ApiModelProperty(value = "备注传递订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderRemarkType;

    @ApiModelProperty(value = "备注内容")
    private String remark;

    @ApiModelProperty(value = "备注传递是否提交(0:未提交 1:已提交)")
    private Integer remarkSubmit;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
