package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 出运计划单校验源单收款计划查询响应类
 *
 * @author kimi
 * @since 2024-03-07
 **/
@Getter
@Setter
@ToString
@ApiModel("出运计划单校验源单收款计划查询响应类")
public class BizSaleOrderCollectionPlanSelRespVo {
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
     * 结算方式中文名称
     */
    @ApiModelProperty(value = "结算方式中文名称")
    @TableField("settlement_method_cn_name")
    private String settlementMethodCnName;

    /**
     * 结算方式英文名字
     */
    @ApiModelProperty(value = "结算方式英文名字")
    @TableField("settlement_method_en_name")
    private String settlementMethodEnName;


}
