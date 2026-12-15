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
public class PrimaryAssociatedOtherArchiveInfo implements Serializable {
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("名称")
    private String name;

    @ApiModelProperty("编码")
    private String code;

    @ApiModelProperty("简称")
    private String shortName;

    @ApiModelProperty("分管人姓名")
    private String managerNameStr;

    @ApiModelProperty("分类")
    private String category;

    @ApiModelProperty("等级")
    private Integer level;
}
