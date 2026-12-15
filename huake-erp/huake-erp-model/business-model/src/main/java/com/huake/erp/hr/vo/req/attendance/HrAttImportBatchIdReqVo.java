package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 考勤导入批次ID请求。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("考勤导入批次ID请求")
public class HrAttImportBatchIdReqVo {
    /**
     * 当前组织的导入批次ID。
     */
    @NotNull
    @ApiModelProperty(value = "当前组织的导入批次ID", required = true)
    private Long batchId;
}
