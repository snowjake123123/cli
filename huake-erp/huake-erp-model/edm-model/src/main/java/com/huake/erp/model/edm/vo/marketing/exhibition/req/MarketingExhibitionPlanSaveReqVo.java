package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanBudget;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanProvider;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanStaff;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 参展计划保存入参。
 *
 * @author sunxk
 */
@Data
@ApiModel("参展计划保存入参")
public class MarketingExhibitionPlanSaveReqVo {

    @ApiModelProperty("参展计划ID，空则新增")
    private Long id;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次ID")
    private Long exhibitionSessionId;

    @ApiModelProperty("负责人ID")
    private Long ownerUserId;

    @ApiModelProperty("负责人名称")
    private String ownerUserName;

    @ApiModelProperty("负责人部门ID")
    private Long ownerDeptId;

    @ApiModelProperty("负责人部门名称")
    private String ownerDeptName;

    @ApiModelProperty("出发日期")
    private Date departureDate;

    @ApiModelProperty("返回日期")
    private Date returnDate;

    @ApiModelProperty("计划目标")
    private String planGoal;

    @ApiModelProperty("展位号")
    private String boothNo;

    @ApiModelProperty("展位数量/面积")
    private String boothScale;

    @ApiModelProperty("参展类型ID")
    private Long exhibitTypeId;

    @ApiModelProperty("参展类型名称")
    private String exhibitTypeName;

    @ApiModelProperty("预算合计")
    private BigDecimal totalBudgetAmount;

    @ApiModelProperty("预算合计币种")
    private String totalBudgetCurrency;

    @ApiModelProperty("人员安排")
    private List<MarketingExhibitionPlanStaff> staffList;

    @ApiModelProperty("费用预算")
    private List<MarketingExhibitionPlanBudget> budgetList;

    @ApiModelProperty("服务商")
    private List<MarketingExhibitionPlanProvider> providerList;

    @ApiModelProperty("乐观锁版本")
    private Integer version;

    @ApiModelProperty("流程实例ID，未开启审批传0")
    private Long instanceId;
}
