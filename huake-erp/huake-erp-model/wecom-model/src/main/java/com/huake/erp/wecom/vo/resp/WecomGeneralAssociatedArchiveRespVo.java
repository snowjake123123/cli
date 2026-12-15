package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企微客户普通关联ERP档案信息。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
public class WecomGeneralAssociatedArchiveRespVo {

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案类型")
    private String archiveType;

    @ApiModelProperty("档案名称")
    private String archivedName;

    @ApiModelProperty("档案编码")
    private String archivedCode;

    @ApiModelProperty("档案简称")
    private String archivedShortName;

    @ApiModelProperty("分管人姓名")
    private String managerNameStr;
}
