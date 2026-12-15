package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("菜单下用户数量请求实体类")
public class EmailCrmArchivesCountReqVo extends PermissionParamVo {

    /**
     * 部门id集合
     */
    @ApiModelProperty(value = "部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty(value = "组织Id", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "新客户展示时间范围")
    private Date newCustomerDate;
}
