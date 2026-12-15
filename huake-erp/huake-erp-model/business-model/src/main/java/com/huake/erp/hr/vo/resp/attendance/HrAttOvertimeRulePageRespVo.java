package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 加班规则分页列表响应。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班规则分页列表响应")
public class HrAttOvertimeRulePageRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("规则名称")
    private String ruleName;

    @ApiModelProperty("工作日规则摘要（允许状态｜计算方式｜结算方式）")
    private String workdaySummary;

    @ApiModelProperty("休息日规则摘要")
    private String restdaySummary;

    @ApiModelProperty("节假日规则摘要")
    private String holidaySummary;

    @ApiModelProperty("负责人用户ID")
    private Long ownerUserId;

    @ApiModelProperty("负责人姓名")
    private String ownerUserName;

    @ApiModelProperty("适用人群摘要（全公司 / 部门人员名摘要）")
    private String scopeSummary;

    @ApiModelProperty("是否全公司默认规则：1是 2否")
    private Integer isDefault;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}
