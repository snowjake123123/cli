package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaParamPageReqVo", description = "目标参数分页查询条件")
public class SaleQuotaParamPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3849557825582071811L;

    @ApiModelProperty("目标年份")
    private Integer year;

    @ApiModelProperty("部门ID列表")
    private List<Long> deptIds;

    @ApiModelProperty("岗位ID列表")
    private List<Long> postIds;
}
