package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 单个人员映射操作。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("单个人员映射操作")
public class HrAttImportMappingItemReqVo {
    /**
     * 本批需要处理的人员映射记录ID。
     */
    @NotNull
    @ApiModelProperty(value = "本批需要处理的人员映射记录ID", required = true)
    private Long mappingId;

    /**
     * 人员映射状态，与响应统一：1已匹配、3已忽略；2待确认不允许主动保存。
     */
    @NotNull
    @ApiModelProperty(value = "人员映射状态：1已匹配、3已忽略；不接受2待确认", required = true, allowableValues = "1,3")
    private Integer mappingStatus;

    /**
     * 匹配的当前组织员工档案ID；mappingStatus=1时必填，不使用外部工号。
     */
    @ApiModelProperty(value = "匹配的当前组织员工档案ID；mappingStatus=1时必填，不使用外部工号")
    private Long employeeId;
}
