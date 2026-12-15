package com.huake.erp.file.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 批量预览或修复全库的历史异常文件，保留原删除状态。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
@Getter
@Setter
@ApiModel(description = "历史附件修复请求")
public class FileHistoryRepairReqVo {

    /**
     * 默认只读预览，只有明确传 false 才复制文件并更新记录。
     */
    @ApiModelProperty(value = "是否仅预览，默认true", example = "true")
    private Boolean dryRun = true;
}
