package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企微客户主关联ERP业务伙伴档案信息。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
public class WecomPrimaryAssociatedOtherArchiveRespVo {

    @ApiModelProperty("档案ID")
    private Long id;

    @ApiModelProperty("档案名称")
    private String name;

    @ApiModelProperty("档案编码")
    private String code;

    @ApiModelProperty("档案简称")
    private String shortName;

    @ApiModelProperty("分管人姓名")
    private String managerNameStr;

    @ApiModelProperty("分类")
    private String category;

    @ApiModelProperty("等级")
    private Integer level;
}
