package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;
import java.util.List;

/**
 * 拜访记录分页入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("拜访记录分页入参")
public class MarketingExhibitionVisitPageReqVo extends PageVO {

    @ApiModelProperty(value = "当前租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty("参展计划ID")
    private Long planId;

    @ApiModelProperty("归档状态集合：0未建档，1已建档")
    private List<Integer> archiveStatuses;

    @ApiModelProperty("公司类型")
    private List<Integer> companyTypes;

    @ApiModelProperty("联系人漏斗ID集合")
    private List<Long> contactFunnelIds;

    @ApiModelProperty("拜访开始时间")
    private Date visitTimeBegin;

    @ApiModelProperty("拜访结束时间")
    private Date visitTimeEnd;
}
