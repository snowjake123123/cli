package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PerformanceTrendReqVo", description = "目标趋势查询条件")
public class PerformanceTrendReqVo {

    private String userId;

    private String deptId;

    private Integer year;
}
