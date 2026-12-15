package com.huake.erp.chat.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Getter
@Setter
public class GeneralAssociatedArchiveInfo implements Serializable {
    @ApiModelProperty("档案Id")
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
