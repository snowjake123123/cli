package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.business.entity.BizGiveawayOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 赠品订单详情返回对象
 *
 * @author jiangzc
 * @since 2023-09-19
 */

@Getter
@Setter
@ToString
@ApiModel("赠品订单详情返回对象")
public class BizGiveawayOrderDetailVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -3923195132988328609L;

    @ApiModelProperty(value = "基础信息")
    private BizGiveawayOrderBase base;

    @ApiModelProperty(value = "产品信息")
    private List<BizGiveawayOrderProduct> products;

    @ApiModelProperty(value = "交易信息")
    private BizGiveawayOrderTrade trade;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo mark;

    @ApiModelProperty("运输方案")
    private List<BizOrderTransPlanCard> transPlans;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;
}
