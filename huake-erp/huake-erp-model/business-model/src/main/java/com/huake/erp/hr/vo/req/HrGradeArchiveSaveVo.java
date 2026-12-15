package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 职级档案保存参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@ApiModel(value = "HrGradeArchiveSaveVo", description = "职级档案保存参数")
public class HrGradeArchiveSaveVo {

    @ApiModelProperty("主表ID（编辑时传入）")
    private Long id;

    @ApiModelProperty("档案编号")
    @Size(max = 64, message = "{Size.HrGradeArchiveSaveVo.archiveCode}")
    private String archiveCode;

    @NotNull(message = "{NotNull.HrGradeArchiveSaveVo.employeeId}")
    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("技术类")
    private List<HrGradeArchiveLevelVo> levelVos;
}
