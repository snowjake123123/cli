package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.SaleQuotaEmp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaDeptEditVo", description = "部门目标保存Vo")
public class SaleQuotaDeptEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6257977014829991022L;


    @ApiModelProperty("年份")
    @NotNull(message = "年份不能为空")
    private Integer year;

    @ApiModelProperty("部门ID")
    @NotNull(message = "部门ID不能为空")
    private Long deptId;

    @ApiModelProperty("员工目标列表")
    @NotNull(message = "员工目标列表不能为空")
    private List<SaleQuotaEmp> saleQuotaEmpList;
}
