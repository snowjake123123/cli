package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 考勤导入手动匹配员工候选列表请求，不接收分页参数。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel("考勤导入手动匹配员工候选列表请求")
public class HrAttImportEmployeePageReqVo extends KeywordVo {

    /**
     * 手动匹配人员所属的导入批次ID。
     */
    @NotNull
    @ApiModelProperty(value = "手动匹配人员所属的导入批次ID", required = true)
    private Long batchId;
}
