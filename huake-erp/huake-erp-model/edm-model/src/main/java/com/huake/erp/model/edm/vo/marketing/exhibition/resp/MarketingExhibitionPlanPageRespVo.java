package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 参展计划分页返参。
 *
 * @author sunxk
 */
@Data
@ApiModel(value = "MarketingExhibitionPlanPageRespVo", description = "参展计划分页返参")
public class MarketingExhibitionPlanPageRespVo {

    @ApiModelProperty("参展计划ID")
    private Long id;

    @ApiModelProperty("计划编号")
    private String planCode;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会名称")
    private String exhibitionName;

    @ApiModelProperty("届次ID")
    private Long exhibitionSessionId;

    @ApiModelProperty("届次名称")
    private String sessionName;

    @ApiModelProperty("参展类型ID")
    private Long exhibitTypeId;

    @ApiModelProperty("参展类型名称")
    private String exhibitTypeName;

    @ApiModelProperty("计划状态")
    private Integer planStatus;

    @ApiModelProperty("审批状态")
    private Integer approvalStatus;

    @ApiModelProperty("负责人ID")
    private Long ownerUserId;

    @ApiModelProperty("负责人名称")
    private String ownerUserName;

    @ApiModelProperty("负责人部门ID")
    private Long ownerDeptId;

    @ApiModelProperty("负责人部门名称")
    private String ownerDeptName;

    @ApiModelProperty("出发日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date departureDate;

    @ApiModelProperty("返回日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date returnDate;

    @ApiModelProperty("预算合计")
    private BigDecimal totalBudgetAmount;

    @ApiModelProperty("预算币种")
    private String totalBudgetCurrency;

    @ApiModelProperty("参与人员数")
    private Integer staffCount;

    @ApiModelProperty("拜访记录数")
    private Integer visitCount;

    @ApiModelProperty("版本")
    private Integer version;

    @ApiModelProperty("参展目标")
    private String planGoal;

    @ApiModelProperty("展位号")
    private String boothNo;

    @ApiModelProperty("展位规模")
    private String boothScale;

    @ApiModelProperty("创建人姓名")
    private String createName;
}
