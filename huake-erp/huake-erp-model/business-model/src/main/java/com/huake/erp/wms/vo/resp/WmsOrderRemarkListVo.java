package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author zhangfan
 * @since 2024-04-16
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsOrderRemarkListVo", description = "备注传递列表数据")
public class WmsOrderRemarkListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6839224255623332062L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "备注订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;

    @ApiModelProperty(value = "备注订单类型名称")
    private String orderTypeStr;

    @ApiModelProperty(value = "备注传递订单id")
    private Long orderRemarkId;

    @ApiModelProperty(value = "备注传递订单编码")
    private String orderRemarkCode;

    @ApiModelProperty(value = "备注传递订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderRemarkType;

    @ApiModelProperty(value = "备注传递订单类型名称")
    private String orderRemarkTypeStr;

    @ApiModelProperty(value = "备注内容")
    private String remark;

    @ApiModelProperty(value = "备注时间")
    private Date remarkTime;

    @ApiModelProperty(value = "备注传递是否提交(0:未提交 1:已提交)")
    private Integer remarkSubmit;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "是否为自己创建的备注")
    private Boolean isSelf;


    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
