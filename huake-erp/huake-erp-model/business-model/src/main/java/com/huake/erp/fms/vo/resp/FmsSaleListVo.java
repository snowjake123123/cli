package com.huake.erp.fms.vo.resp;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 销售记录列表响应
 *
 * @author kimi
 * @since 2023-04-11
 **/
@Setter
@Getter
@ToString
@ApiModel(description = "销售记录列表响应", value = "FmsSaleListVo")
public class FmsSaleListVo {
    /**
     * 关联订单id
     */
    @ApiModelProperty("关联订单id")
    private Long relatedOrderId;
    /**
     * 关联订单类型
     */
    @ApiModelProperty("关联订单类型 12内销13出口135跨境订单136在线订单")
    private Integer sourceOrderType;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("订单状态")
    private String orderStatus;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("源单日期")
    private Date sourceOrderDate;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源制单人id")
    private Long sourceOrderCreateBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceOrderCreateName;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源创建人id")
    private Long sourceCreateBy;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源协作人id")
    private Long sourceOrderCooperationBy;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 原始客户id
     */
    private Long originalCustomerId;
    /**
     * 客户编号
     */
    @ApiModelProperty("客户编号")
    private String customerCode;
    /**
     * 国家
     */
    @ApiModelProperty("国家")
    private String countryName;
    /**
     * 收款状态
     */
    @ApiModelProperty("收款状态")
    private Integer receiptStatus;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal orderAmount;
    /**
     * 未收金额
     */
    @ApiModelProperty("未收金额")
    private BigDecimal unreceivedAmount;
    /**
     * 已收金额
     */
    @ApiModelProperty("已收金额")
    private BigDecimal receivedAmount = BigDecimal.ZERO;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;
    /**
     * 可认领人
     */
    @ApiModelProperty("可认领人")
    private List<SysUserListVo> claimantList = new ArrayList<>();
}
