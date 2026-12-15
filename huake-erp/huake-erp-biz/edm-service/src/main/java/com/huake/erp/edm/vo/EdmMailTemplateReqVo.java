package com.huake.erp.edm.vo;

import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.enums.EdmTemplateTypeEnum;
import com.huake.erp.model.edm.vo.EdmTemplateTagVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * EDM邮箱模板新增编辑入参VO
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "EdmMailTemplateReqVo邮箱模板", description = "EDM邮箱模板新增编辑入参VO")
public class EdmMailTemplateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("模板id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmMailTemplateReqVo.templateId}")
    private Long templateId;

    @ApiModelProperty("模板名称")
    @NotBlank(message = "{NotBlank.EdmMailTemplateReqVo.templateName}")
    private String templateName;

    @ApiModelProperty("模板主题")
    @NotBlank(message = "{NotBlank.EdmMailTemplateReqVo.templateSubject}")
    private String templateSubject;

    /**
     * @see EdmTemplateTypeEnum
     */
    @ApiModelProperty("模板类型 0-公共模板 1-个人模板 2-推荐模板")
    @NotNull(message = "{NotNull.EdmMailTemplateReqVo.templateType}")
    private Integer templateType;

    @ApiModelProperty("模板内容")
    @NotBlank(message = "{NotBlank.EdmMailTemplateReqVo.templateContent}")
    private String templateContent;

    @ApiModelProperty("模板描述")
    private String templateRemark;

    @ApiModelProperty("模板标签")
    private List<EdmTemplateTagVo> tagVoList;

    @ApiModelProperty("文件信息 objType = 24")
    private BizFileReq fileReq;

}
