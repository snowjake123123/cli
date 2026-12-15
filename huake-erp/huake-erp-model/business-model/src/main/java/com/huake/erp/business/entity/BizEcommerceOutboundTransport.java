package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 电商出库单运输信息表
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@TableName("biz_ecommerce_outbound_transport")
@ApiModel(value = "BizEcommerceOutboundTransport对象", description = "电商出库单运输信息表")
public class BizEcommerceOutboundTransport implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("出库单id")
    private Long outboundId;

    @ApiModelProperty("运输单号")
    private String trackingNumber;

    @ApiModelProperty("承运商名称")
    private String carrierName;

    @ApiModelProperty("承运商id")
    private Long carrierId;

    @ApiModelProperty("包裹数")
    private Integer parcelCount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("运费")
    private BigDecimal freight;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
