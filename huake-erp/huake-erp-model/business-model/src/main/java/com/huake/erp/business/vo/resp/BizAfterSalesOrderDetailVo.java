package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 售后服务单-详情数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "BizAfterSalesOrderVo", description = "售后服务单-详情数据")
public class BizAfterSalesOrderDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty("聊天群组id")
    private Long chatGroupId;

    @ApiModelProperty(value = "售后服务单-信息")
    private BizAfterSalesOrder base;

    @ApiModelProperty(value = "售后服务单-产品信息")
    private List<BizAfterSalesOrderProductSpuRespVo> productList;

    @ApiModelProperty(value = "运输方案卡片")
    private BizOrderTransPlanCard transPlanCard;

}

