package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Date;

/**
 * 签到统计查询，不提供人员、状态及范围选择器。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("签到统计查询")
public class HrAttSignInStatQueryReqVo extends HrAttSignInScopeReqVo {

    /**
     * 排行默认每页20条，服务端校验上限200条。
     */
    public HrAttSignInStatQueryReqVo() {
        setPageSize(20);
    }

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("开始日期（含），默认结束日期前6日，UTC+8")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("结束日期（含），默认今天，UTC+8")
    private LocalDate endDate;

    @ApiModelProperty("趋势周期：1天（默认） 2周（周一起） 3月 4季度")
    private Integer periodType = 1;

    @ApiModelProperty("排行维度：1人员 2对象 3部门；默认团队人员榜、本人对象榜")
    private Integer rankType;

    @JsonIgnore
    @ApiModelProperty(value = "查询起点，含", hidden = true)
    private Date rangeStart;

    @JsonIgnore
    @ApiModelProperty(value = "查询终点，不含", hidden = true)
    private Date rangeEnd;
}
