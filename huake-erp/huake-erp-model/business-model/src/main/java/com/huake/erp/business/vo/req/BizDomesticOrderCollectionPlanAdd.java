package com.huake.erp.business.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-03-06
 */

@Getter
@Setter
@ToString
@ApiModel("内销订单新增收款计划实体类")
public class BizDomesticOrderCollectionPlanAdd {

    @ApiModelProperty(value = "主键id")
    private Long planId;
    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long orderId;

    @ApiModelProperty(value = "结算方式id", notes = "调取基础资料结算方式手动选择")
    private Long settlementMethodId;

    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty(value = "结算方式")
    private String settlementMethodName;

    /**
     * 收款日期
     */
    @ApiModelProperty(value = "收款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date collectionTime;

    @ApiModelProperty(value = "自然日")
    private Integer naturalDayNum;

    /**
     * 比例 （存储百分数）
     */
    @ApiModelProperty(value = "比例 （存储百分数）")
    private BigDecimal proportion;
    /**
     * 金额
     */
    @ApiModelProperty(value = "金额")
    private BigDecimal amount;

    /**
     * 收款类型
     */
    @ApiModelProperty(value = "付款类型  0:首付款 1 中期款 2 尾款 3 全款")
    private Integer collectionType;

    /**
     * 结算方式id
     */
    @ApiModelProperty(name = "支付属性id")
    private Long paymentAttributeId;
    /**
     * 结算方式
     */
    @ApiModelProperty(name = "支付属性名称")
    private String paymentAttributeName;

}
