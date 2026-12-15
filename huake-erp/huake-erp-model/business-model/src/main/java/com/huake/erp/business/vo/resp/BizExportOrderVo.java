package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizExportOrderBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 出口订单分页列表数据返回数据封装
 *
 * @author heyangyang
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "BizExportOrderVo对象", description = "出口订单-数据返回数据封装")
@EqualsAndHashCode(callSuper = true)
public class BizExportOrderVo extends BizExportOrderBase implements Serializable {

    private static final long serialVersionUID = -8962062751056773589L;

    @ApiModelProperty(value = "赠品信息")
    private List<BizExportGiveawayPageVo> giveawayOrderBaseList;

    @ApiModelProperty("结算方式id")
    private Long clearingFormId;

    @ApiModelProperty("结算方式名称")
    private String clearingFormName;

    @ApiModelProperty("报价单编号")
    private String quotationCode;

    @ApiModelProperty("订单金额大写")
    private String totalOrderAmountInWords;

    @ApiModelProperty(name = "订单所有产品总数")
    private BigDecimal orderProductCount;

    @ApiModelProperty("客户分管人")
    private String chargeUsers;

    @ApiModelProperty("协作人")
    private String cooperationName;
    /**
     * 币别符号
     */
    @ApiModelProperty(value = "币别符号")
    private String currencySymbol;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员")
    private String followerName;

    @ApiModelProperty("待审核人")
    private String todoUser;
}
