package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaDeptReqVo", description = "部门目标查询条件")
public class SaleQuotaDeptReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6257977014829991022L;


    @ApiModelProperty("年份")
    @NotNull(message = "年份不能为空")
    private Integer year;

    @ApiModelProperty("部门ID")
    @NotNull(message = "部门ID不能为空")
    private Long deptId;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "版本id", hidden = true)
    private Long companyId;
}
