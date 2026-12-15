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
@TableName(value = "wms_order_remark_log")
@ApiModel(value = "WmsOrderRemarkLog", description = "业务-订单备注传递表")
public class WmsOrderRemarkLog implements Serializable {

    @Serial
    private static final long serialVersionUID = -63914916193322643L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "remarkId")
    private Long remarkId;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "备注传递订单id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long orderRemarkId;

    @ApiModelProperty(value = "备注传递订单编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String orderRemarkCode;

    @ApiModelProperty(value = "备注传递订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderRemarkType;

    @ApiModelProperty(value = "备注传递订单类型名称")
    private String orderRemarkTypeName;

    @ApiModelProperty(value = "操作类型(1:新增 2:修改 3:删除)")
    private Integer operationType;

    @ApiModelProperty(value = "更改前备注信息")
    private String oldRemark;

    @ApiModelProperty(value = "更改后备注信息")
    private String remark;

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
