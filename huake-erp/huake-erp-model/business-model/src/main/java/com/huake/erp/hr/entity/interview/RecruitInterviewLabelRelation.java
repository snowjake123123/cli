package com.huake.erp.hr.entity.interview;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString
@TableName("recruit_interview_label_relation")
@ApiModel("面试管理信息与标签关联表")
public class RecruitInterviewLabelRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = 7845076011506777958L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("interview_id")
    @ApiModelProperty("面试id")
    private Long interviewId;

    @TableField("label_id")
    @ApiModelProperty("标签id")
    private Long labelId;

}
