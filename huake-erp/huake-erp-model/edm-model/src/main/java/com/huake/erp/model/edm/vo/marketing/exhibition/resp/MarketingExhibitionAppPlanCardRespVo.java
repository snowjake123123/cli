package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 移动端参展计划卡片返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("移动端参展计划卡片返参")
public class MarketingExhibitionAppPlanCardRespVo {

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

    @ApiModelProperty("展馆")
    private String venue;

    @ApiModelProperty("计划状态")
    private Integer planStatus;

    @ApiModelProperty("出发日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date departureDate;

    @ApiModelProperty("返回日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date returnDate;

    @ApiModelProperty("拜访记录数")
    private Integer visitCount;
}
