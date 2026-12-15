package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Length;

import java.io.Serial;
import java.util.Date;

/**
 * 任务模板
 *
 * @author lw
 * @since 2024-10-27
 */
@TableName("co_task_template")
@ApiModel(value = "CoTaskTemplate对象", description = "任务模板表")
@Setter
@Getter
public class CoTaskTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 模板id
     */
    @TableId(value = "template_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("模板id")
    private Long templateId;

    /**
     * 模板编号
     */
    @ApiModelProperty("模板编号")
    private String templateCode;

    /**
     * 模板标题
     */
    @ApiModelProperty("模板标题")
    private String title;

    /**
     * 模板内容
     */
    @ApiModelProperty("模板内容")
    @Length(max = 200000, message = "内容长度不能超过{max}")
    private String content;

    /**
     * 任务类型 0常规,1标准
     */
    @ApiModelProperty("任务类型")
    private Integer taskType;

    /**
     * 任务等级：0员工,1团队,2公司
     */
    @ApiModelProperty("任务等级")
    private Integer taskLevel;

    /**
     * 任务优先等级id
     */
    @ApiModelProperty("任务优先等级id")
    private Long priorityLevelId;

    /**
     * 是否启用 0启用 1禁用
     */
    @ApiModelProperty("是否启用 0启用 1禁用")
    private Integer enable;

    /**
     * 是否自动生成，0否，1是
     */
    @ApiModelProperty("是否自动生成，0否，1是")
    @TableField(value = "is_auto")
    private Boolean auto;

    /**
     * 子任务个数
     */
    @ApiModelProperty("子任务个数")
    private Integer subTaskCount;

    /**
     * 预计工时
     */
    @ApiModelProperty("预计工时")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Double planWorkHour;

    /**
     * 最后生成任务时间
     */
    @ApiModelProperty("最后生成任务时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastGenerateTime;

    /**
     * 下次生成任务时间
     */
    @ApiModelProperty("下次生成任务时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date nextGenerateTime;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
}
