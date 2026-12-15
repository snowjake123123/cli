package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateVariableConfig;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 模板保存请求
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailTemplateSaveReq", description = "模板保存请求")
public class EdmUmailTemplateSaveReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -1642549864123461579L;

    @ApiModelProperty("模板ID（更新时必填）")
    private Long id;

    @NotBlank(message = "模板名称不能为空")
    @ApiModelProperty(value = "模板名称", required = true)
    private String name;

    @NotBlank(message = "模板主题不能为空")
    @ApiModelProperty(value = "模板主题", required = true)
    private String subject;

    @ApiModelProperty("模板类型：1促销活动 2新品发布 3节日祝福 4客户关怀 5产品介绍")
    private Integer type;

    @ApiModelProperty("模板内容")
    private String content;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("共享用户ID列表")
    private List<Long> shareUserIds;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("模板变量列表")
    private List<EdmUmailTemplateVariableConfig> variables;
}
