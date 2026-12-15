package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.SaleQuotaEmp;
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
@ApiModel(value = "SaleQuotaEmpPageRespVo", description = "员工目标分页查询结果")
public class SaleQuotaEmpPageRespVo extends SaleQuotaEmp {

    @ApiModelProperty("员工姓名")
    private String userName;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("月业绩目标提示")
    private String performanceQuotaTips;

    @ApiModelProperty(value = "往年订单总额")
    private BigDecimal lastYearOrderTotal;

    @ApiModelProperty(value = "往年实收总额")
    private BigDecimal lastYearReceiveTotal;

}
