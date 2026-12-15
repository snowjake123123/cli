package com.huake.erp.business.vo.req;

import com.huake.erp.user.entity.SysUserDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaParamReqVo", description = "目标参数员工查询条件")
public class SaleQuotaParamReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6257977014829991022L;


    @ApiModelProperty("年份")
    @NotNull(message = "年份不能为空")
    private Integer year;

    @ApiModelProperty("员工ID列表")
    @NotNull(message = "员工Id不能为空")
    @Size(min = 1, message = "员工Id不能为空")
    private List<SysUserDept> userDeptIds;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
}
