package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.resp.HrTalkOutlineVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 面谈模板新增/编辑请求（提纲逐项卡片 JSON 数组，GGXM-2771 重构 B9）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTemplateUpsertVo", description = "面谈模板新增/编辑请求")
public class HrTalkTemplateUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID(编辑必填,新增为空)")
    private Long id;

    @NotBlank(message = "模板名称不能为空")
    @Size(max = 50, message = "模板名称长度不能超过50")
    @ApiModelProperty("模板名称(限长50,不判重)")
    private String templateName;

    @NotNull(message = "面谈场景不能为空")
    @ApiModelProperty("面谈场景: 1-11(含绩改面谈)")
    private Integer scene;

    @NotEmpty(message = "面谈提纲不能为空")
    @Valid
    @ApiModelProperty("面谈提纲(逐项卡片,至少1项,按添加顺序编号)")
    private List<HrTalkOutlineVo> outlines;

    @NotNull(message = "启用状态不能为空")
    @ApiModelProperty("启用状态: 1 启用 2 禁用")
    private Integer enableStatus;
}
