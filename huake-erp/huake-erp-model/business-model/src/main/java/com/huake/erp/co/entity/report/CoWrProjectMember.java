package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-项目方案参与人
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@TableName("co_wr_project_member")
@ApiModel(value = "CoWrProjectMember对象", description = "工作报告中心-项目方案参与人")
@Setter
@Getter
public class CoWrProjectMember extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 参与人ID
     */
    @TableId(value = "member_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("参与人ID")
    private Long memberId;

    /**
     * 项目方案ID
     */
    @ApiModelProperty("项目方案ID")
    private Long projectId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 用户ID
     */
    @ApiModelProperty("用户ID")
    private Long userId;

    /**
     * 用户姓名
     */
    @ApiModelProperty("用户姓名")
    private String userName;

    /**
     * 排序号
     */
    @ApiModelProperty("排序号")
    private Integer sortNo;
}
