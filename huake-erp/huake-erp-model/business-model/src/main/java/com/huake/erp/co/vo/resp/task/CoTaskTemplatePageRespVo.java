package com.huake.erp.co.vo.resp.task;

import com.huake.erp.co.entity.CoTaskTemplate;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 任务模板分页返回数据
 *
 * @author lw
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoTaskTemplatePageRespVo", description = "任务模板分页返回数据")
public class CoTaskTemplatePageRespVo extends CoTaskTemplate implements Serializable {

    /**
     * 类型名称 0常规,1标准
     */
    @ApiModelProperty("类型名称 0常规,1标准")
    private String typeName;
    /**
     * 等级名称
     */
    @ApiModelProperty("等级名称")
    private String taskLevelName;
    /**
     * 优先等级名称
     */
    @ApiModelProperty("优先等级名称")
    private String priorityLevelName;

    @ApiModelProperty("负责人类型 0：员工 1：岗位 2：部门")
    private Integer mainType;
    /**
     * 负责人id
     */
    @ApiModelProperty("负责人id")
    private List<Long> mainId;

    /**
     * 负责人名称
     */
    @ApiModelProperty("负责人名称")
    private List<String> mainName;

    @ApiModelProperty("参与人id")
    private List<Long> joinId;
    /**
     * 参与人名称
     */
    @ApiModelProperty("参与人名称")
    private List<String> joinName;

    @ApiModelProperty("抄送人id")
    private List<Long> remindId;
    /**
     * 抄送人人名称
     */
    @ApiModelProperty("抄送人名称")
    private List<String> remindName;

    /**
     * 标签
     */
    @ApiModelProperty("标签")
    private List<CoTaskTagReferenceVo> taskTags;
}
