package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 采购订单产品历史价列表筛选条件
 *
 * @author kimi
 * @since 2024-11-04
 **/
@Getter
@Setter
@ToString
@ApiModel("采购订单产品历史价列表筛选条件")
public class BizPurchaseProductHistorySelVo extends PageVO {
    @ApiModelProperty(value = "产品skuid")
    private Long skuPdId;

    @ApiModelProperty(value = "开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

}
