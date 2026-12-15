package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.business.entity.BizGiveawayOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-09-19
 */
@Getter
@Setter
@ToString
@ApiModel("内销订单新增实体类")
public class BizGiveawayOrderAddReqVo {

    @ApiModelProperty(value = "基础信息")
    @Valid
    private BizGiveawayOrderBaseAdd orderBase;

    @ApiModelProperty(value = "产品信息")
    @Valid
    private List<BizGiveawayOrderProduct> orderProducts;

    @ApiModelProperty(value = "交易信息")
    private BizGiveawayOrderTrade orderTrade;

    @ApiModelProperty(value = "唛头信息")
    private BizExportMark mark;

    @ApiModelProperty(value = "运输方案")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
