package com.huake.erp.hr.entity.interview;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_label_manage")
@ApiModel("面试管理标签信息表")
public class RecruitLabelManage extends BaseModel {

    @Serial
    private static final long serialVersionUID = 3655882612025165550L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("colour")
    @ApiModelProperty("标签颜色")
    private String colour;

    @TableField("description")
    @ApiModelProperty("信息值")
    private String description;

    @TableField("status")
    @ApiModelProperty("信息状态")
    private Boolean status;

    @TableField("type")
    @ApiModelProperty("标签类型；1-面试管理标签；2-人才档案标签")
    private Integer type;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
