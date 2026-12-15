package com.huake.erp.edm.vo;

import com.huake.erp.model.edm.entity.EdmMailTemplate;
import com.huake.erp.model.edm.vo.EdmTemplateTagVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.util.List;

/**
 * EDM邮箱模板
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmMailTemplateRespVo邮箱模板", description = "EDM邮箱模板详情")
public class EdmMailTemplateRespVo extends EdmMailTemplate {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("模板标签")
    @NotEmpty(message = "{NotEmpty.EdmMailTemplateRespVo.tagVoList}")
    private List<EdmTemplateTagVo> tagVoList;

    @ApiModelProperty("文件信息")
    private List<BizFileResp> fileResp;


}
