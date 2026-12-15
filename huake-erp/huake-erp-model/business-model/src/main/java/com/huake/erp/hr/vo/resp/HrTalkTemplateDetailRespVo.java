package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 面谈模板详情响应（从模板发起面谈时前端预填提纲依据）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTemplateDetailRespVo", description = "面谈模板详情响应")
public class HrTalkTemplateDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("模板名称")
    private String templateName;

    @ApiModelProperty("面谈场景: 1-11")
    private Integer scene;

    @ApiModelProperty("面谈场景名称")
    private String sceneName;

    @ApiModelProperty("面谈提纲")
    private List<HrTalkOutlineVo> outlines;

    @ApiModelProperty("启用状态: 1 启用 2 禁用")
    private Integer enableStatus;

    @ApiModelProperty("启用状态名称")
    private String enableStatusName;

    @ApiModelProperty("创建人姓名")
    private String createName;
}
