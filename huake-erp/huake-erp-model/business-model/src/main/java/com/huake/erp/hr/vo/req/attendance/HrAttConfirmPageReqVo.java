package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

/**
 * 考勤确认单列表请求。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤确认单列表请求")
public class HrAttConfirmPageReqVo extends PageVO {

    @ApiModelProperty("考勤月份，格式 yyyy-MM")
    private String statMonth;

    @ApiModelProperty(value = "指定确认单ID，仅单行导出时由服务端设置", hidden = true)
    private Long confirmId;

    @ApiModelProperty("凭证状态：1有效 2已失效")
    private Integer certStatus;

    @ApiModelProperty(value = "是否可查看全部员工档案", hidden = true)
    private Boolean hasAllPermission;

    @ApiModelProperty(value = "授权部门ID", hidden = true)
    private Set<Long> permissionDeptIds;

    @ApiModelProperty(value = "授权员工档案ID", hidden = true)
    private Set<Long> permissionEmployeeIds;
}
