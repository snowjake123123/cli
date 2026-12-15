package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 岗位表(SysPost)实体类
 *
 * @author sunxk
 * @since 2022-12-26
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_post")
@ApiModel(value = "SysPost", description = "岗位表")
public class SysPost extends BaseModel {

    @Serial
    private static final long serialVersionUID = 632163720163401775L;

    @TableId
    @ApiModelProperty("岗位id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysPost.postId}")
    private Long postId;

    @ApiModelProperty("父节点ID")
    private Long parentId;

    @ApiModelProperty("所属组织ID")
    private Long orgId;

    @ApiModelProperty("岗位编码")
    private String postCode;

    @ApiModelProperty("岗位中文名称")
    @NotBlank(message = "{NotBlank.SysPost.postName}")
    private String postName;

    @ApiModelProperty("岗位英文名称")
    private String postEnName;

    @ApiModelProperty("岗位对外名称")
    private String postOuterName;

    @TableField("post_alias")
    @ApiModelProperty("岗位别名,多个以逗号分隔")
    private String postAlias;

    @ApiModelProperty("岗位状态：0：启用，1：未启用|禁用")
    @NotNull(message = "{NotNull.SysPost.postStatus}")
    private Integer postStatus;

    @ApiModelProperty("岗位序列ID")
    @TableField("post_seq_id")
    private Long postSeqId;

    @ApiModelProperty("职级起始ID")
    @TableField("level_range_start_id")
    private Long levelRangeStartId;

    @ApiModelProperty("职级结束ID")
    @TableField("level_range_end_id")
    private Long levelRangeEndId;

    @ApiModelProperty("部门ids")
    @NotEmpty(message = "{NotEmpty.SysPost.deptIds}")
    @TableField(exist = false)
    private List<Long> deptIds;

}

