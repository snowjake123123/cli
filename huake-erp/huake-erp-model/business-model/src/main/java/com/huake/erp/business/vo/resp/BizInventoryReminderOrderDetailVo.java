package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizInventoryReminderProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 入库提醒单详情返回对象
 *
 * @author
 * @since 2025-04-09
 */
@Getter
@Setter
@ToString
@ApiModel("入库提醒单详情返回对象")
public class BizInventoryReminderOrderDetailVo {

    @ApiModelProperty("入库提醒单信息")
    private BizInventoryReminderOrderPageRespVo noticeOrder;

    /**
     * 产品信息
     */
    @ApiModelProperty("产品信息")
    private List<BizInventoryReminderProduct> orderProducts;

}
