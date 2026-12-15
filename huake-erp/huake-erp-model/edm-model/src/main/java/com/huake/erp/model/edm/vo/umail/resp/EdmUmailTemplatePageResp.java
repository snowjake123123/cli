package com.huake.erp.model.edm.vo.umail.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 模板分页响应
 *
 * @author lwk
 * @since 2026-03-20
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailTemplatePageResp", description = "模板分页响应")
public class EdmUmailTemplatePageResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -3041068668125088686L;

    @ApiModelProperty("模板ID")
    private Long id;

    @ApiModelProperty("模板名称")
    private String name;

    @ApiModelProperty("邮件主题")
    private String subject;

    @ApiModelProperty("模板类型：1促销活动 2新品发布 3节日祝福 4客户关怀 5产品介绍")
    private Integer type;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("预估点数")
    private Integer estimatedPoints;

    @ApiModelProperty("列表缩略图")
    private List<BizFileResp> coverImages;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("是否是我的以及下级的 0否 1是")
    private Boolean isMyAndSub;
}
