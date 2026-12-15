package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-项目方案附件参数
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectAttachmentReqVo", description = "工作报告中心-项目方案附件参数")
public class CoWrProjectAttachmentReqVo implements Serializable {

    @ApiModelProperty("项目方案ID")
    private Long projectId;

    @ApiModelProperty("文件ID集合")
    private List<Long> fileIds;
}
