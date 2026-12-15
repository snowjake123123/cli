package com.huake.erp.model.edm.vo.umail.resp;

import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateVariableConfig;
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
 * 模板详情响应
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailTemplateDetailResp", description = "模板详情响应")
public class EdmUmailTemplateDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1785201426994138868L;

    @ApiModelProperty("模板ID")
    private Long id;

    @ApiModelProperty("模板名称")
    private String name;

    @ApiModelProperty("模板主题")
    private String subject;

    @ApiModelProperty("模板类型：1促销活动 2新品发布 3节日祝福 4客户关怀 5产品介绍")
    private Integer type;

    @ApiModelProperty("模板内容")
    private String content;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("共享用户列表")
    private List<UserIdName> shareUsers;

    @ApiModelProperty("文件列表")
    private List<BizFileResp> bizFileRespList;

    @ApiModelProperty("模板变量")
    private List<EdmUmailTemplateVariableConfig> variables;

}
