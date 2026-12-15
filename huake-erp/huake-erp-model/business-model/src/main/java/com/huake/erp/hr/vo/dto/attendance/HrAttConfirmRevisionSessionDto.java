package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 导入预览通过后的短期修订会话。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmRevisionSessionDto {
    @ApiModelProperty("预览ID")
    private String previewId;
    @ApiModelProperty("预览数据版本")
    private String dataVersion;
    @ApiModelProperty("租户ID")
    private Long tenantId;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("操作者ID")
    private Long operatorId;
    @ApiModelProperty("文件名")
    private String fileName;
    @ApiModelProperty("文件字节数")
    private Integer fileSize;
    @ApiModelProperty("修订项")
    private List<HrAttConfirmRevisionItemDto> items;
}
