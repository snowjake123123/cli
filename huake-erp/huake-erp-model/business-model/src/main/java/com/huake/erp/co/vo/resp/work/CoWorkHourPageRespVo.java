package com.huake.erp.co.vo.resp.work;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 计划管理列表返回数据
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWorkHourPageRespVo", description = "计划管理列表返回数据")
public class CoWorkHourPageRespVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 主题
     */
    @ApiModelProperty("主题")
    private String theme;

    /**
     * 类型
     */
    @ApiModelProperty("类型")
    private String type;

    /**
     * 跳转类型
     * 1：我的任务 2：团队任务 3：公司任务
     * (1:我的计划 2:团队计划 3:公司计划)
     */
    @ApiModelProperty("跳转类型（1：我的任务 2：团队任务 3：公司任务 1:我的计划 2:团队计划 3:公司计划)）")
    private String jumpType;

    /**
     * 1：标准任务 2：普通任务
     */
    @ApiModelProperty("1：标准任务 2：普通任务")
    private String categoryId;

    /**
     * 计划负责人名称（逗号分隔）
     */
    @ApiModelProperty("计划负责人名称（逗号分隔）")
    private String managerNameStr;

    /**
     * 计划负责人名称
     */
    @ApiModelProperty("计划负责人名称集合")
    private Set<String> managerNames;

    /**
     * 计划参与人名称（逗号分隔）
     */
    @ApiModelProperty("计划参与人名称（逗号分隔）")
    private String remindNameStr;

    /**
     * 计划参与人名称集合
     */
    @ApiModelProperty("计划参与人名称集合")
    private Set<String> remindNames;

    /**
     * 预计工时
     */
    @ApiModelProperty("预计工时")
    private Double estimatedWorkHour;

    /**
     * 实际工时
     */
    @ApiModelProperty("实际工时")
    private Double actualWorkHour;

    /**
     * 父id
     */
    @ApiModelProperty("父id")
    private Long parentId;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;

    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 当前计划任务的子项工时
     */
    List<CoWorkHourPageRespVo> subWorkHours = new ArrayList<>();

}
