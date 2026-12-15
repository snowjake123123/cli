package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeFileJob;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-17
 */
@Getter
@Setter
public class HrEmployeeJobRespVo extends HrEmployeeFileJob {

    @ApiModelProperty("司龄")
    private String serviceYears;

    @ApiModelProperty("部门岗位列表")
    private List<HrEmployeeFileDeptPostRespVo> deptPostInfos;
}
