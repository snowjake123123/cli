package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.SaleQuotaParam;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SaleQuotaParamPageRespVo", description = "目标参数分页查询结果")
public class SaleQuotaParamPageRespVo extends SaleQuotaParam {

    @ApiModelProperty("员工姓名")
    private String userName;
    
    @ApiModelProperty("部门名称")
    private String deptName;
    
    @ApiModelProperty("岗位名称")
    private String postName;
    
    @ApiModelProperty("司龄（月）默认值")
    private Integer seniorityMonths;
    
    @ApiModelProperty(value = "上一年实收总额（元）默认值")
    private BigDecimal lastYearReceiveTotal;
    
    @ApiModelProperty("上一年在职月份（月）默认值")
    private Integer lastJobMonths;

    @ApiModelProperty(value = "0正常 1已离职 2已调岗")
    private Integer status;
}
