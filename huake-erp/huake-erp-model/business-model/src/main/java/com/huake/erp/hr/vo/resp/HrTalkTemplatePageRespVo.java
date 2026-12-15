package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 面谈模板分页列表响应
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTemplatePageRespVo", description = "面谈模板分页列表响应")
public class HrTalkTemplatePageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID。
     */
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 模板名称。
     */
    @ApiModelProperty("模板名称")
    private String templateName;

    /**
     * 面谈场景值，范围为 1-11。
     */
    @ApiModelProperty("面谈场景: 1-11")
    private Integer scene;

    /**
     * 面谈场景名称。
     */
    @ApiModelProperty("面谈场景名称")
    private String sceneName;

    /**
     * 面谈提纲项数。
     */
    @ApiModelProperty("提纲项数")
    private Integer outlineCount;

    /**
     * 启用状态：1 启用，2 禁用。
     */
    @ApiModelProperty("启用状态: 1 启用 2 禁用")
    private Integer enableStatus;

    /**
     * 启用状态名称。
     */
    @ApiModelProperty("启用状态名称")
    private String enableStatusName;

    /**
     * 创建人姓名。
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 创建时间（列表仅展示日期，UI 图 2026-09）
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
