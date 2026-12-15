package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-06-05
 */
@Getter
@Setter
@ApiModel(value = "BizAfterSalesOrderUpsertReqVo", description = "售后服务单-新增/修改参数")
public class BizAfterSalesOrderUpsertReqVo implements Serializable {


    @ApiModelProperty("聊天群组id")
    private Long chatGroupId;

    @ApiModelProperty(value = "售后服务单-信息")
    @Valid
    private BizAfterSalesOrder base;

    @ApiModelProperty(value = "售后服务单-产品信息")
    @Valid
    private List<BizAfterSalesSpuItemReq> productList;

    @ApiModelProperty(value = "运输方案卡片（随单保存；未传不做处理）")
    private BizOrderTransPlanCard transPlanCard;

}
