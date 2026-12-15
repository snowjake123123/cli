package com.huake.erp.hr.entity.recruit;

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
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString
@TableName("recruit_talent_label_relation")
@ApiModel("人才档案标签信息")
public class RecruitTalentLabelRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = 7538157375765428104L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("talent_id")
    @ApiModelProperty("人才档案id")
    private Long talentId;

    @TableField("label_id")
    @ApiModelProperty("标签id")
    private Long labelId;

}
