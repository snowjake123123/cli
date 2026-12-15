package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;
import java.util.List;

/**
 * 参展计划分页入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("参展计划分页入参")
public class MarketingExhibitionPlanPageReqVo extends PageVO {

    @ApiModelProperty(value = "当前租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty("展会类别ID集合")
    private List<Long> categoryIds;

    @ApiModelProperty("参展类型ID集合")
    private List<Long> exhibitTypeIds;

    @ApiModelProperty("计划状态集合")
    private List<Integer> planStatuses;

    @ApiModelProperty("审批状态集合")
    private List<Integer> approvalStatuses;

    @ApiModelProperty("负责人ID集合")
    private List<Long> ownerUserIds;

    @ApiModelProperty("日期类型：DEPARTURE/RETURN")
    private String dateType;

    @ApiModelProperty("开始日期")
    private Date dateBegin;

    @ApiModelProperty("结束日期")
    private Date dateEnd;

    @ApiModelProperty("移动端标识")
    private Boolean isApp = false;
}
