package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤导入计划和最终结果共用的来源附件摘要。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入来源附件摘要")
public class HrAttImportFileRespVo {

    /**
     * 来源附件ID，对应hr_att_import_file.id，不是文件下载关联ID。
     */
    @ApiModelProperty("来源附件ID，对应hr_att_import_file.id，不是文件下载关联ID")
    private Long id;

    /**
     * 文件在本批次中的上传顺序。
     */
    @ApiModelProperty("文件在本批次中的上传顺序")
    private Integer fileSeq;

    /**
     * 上传时保留的原始文件名，包含扩展名。
     */
    @ApiModelProperty("上传时保留的原始文件名，包含扩展名")
    private String fileName;
}
