package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 移动端参展计划卡片分页入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("移动端参展计划卡片分页入参")
public class MarketingExhibitionAppPlanPageReqVo extends PageVO {

    @ApiModelProperty("计划状态")
    private Integer planStatus;

    @ApiModelProperty("出发开始时间")
    private Date startTimeBegin;

    @ApiModelProperty("出发结束时间")
    private Date startTimeEnd;
}
