package com.huake.erp.hr.entity;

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

import java.io.Serial;
import java.util.Date;

/**
 * 面谈任务操作记录表（GGXM-2771 重构 R-08：新增/修改/删除留痕，任务物理删除后记录保留，留存清理时一并删除）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_operate_record")
@ApiModel(value = "HrTalkOperateRecord对象", description = "面谈任务操作记录表")
public class HrTalkOperateRecord extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 面谈任务id（任务删除后记录保留）
     */
    @TableField("talk_id")
    @ApiModelProperty("面谈任务id(任务删除后记录保留)")
    private Long talkId;

    /**
     * 面谈编号冗余（任务删除后展示）
     */
    @TableField("code")
    @ApiModelProperty("面谈编号冗余(任务删除后展示)")
    private String code;

    /**
     * 被面谈人姓名冗余
     */
    @TableField("interviewee_name")
    @ApiModelProperty("被面谈人姓名冗余")
    private String intervieweeName;

    /**
     * 面谈场景名冗余
     */
    @TableField("scene_name")
    @ApiModelProperty("面谈场景名冗余")
    private String sceneName;

    /**
     * 操作人账号id（系统生成为-1）
     */
    @TableField("operator_id")
    @ApiModelProperty("操作人账号id(系统生成为-1)")
    private Long operatorId;

    /**
     * 操作人姓名（系统生成为"系统生成"）
     */
    @TableField("operator_name")
    @ApiModelProperty("操作人姓名(系统生成为系统生成)")
    private String operatorName;

    /**
     * 操作类型: 1 新增 2 修改 3 删除
     */
    @TableField("operate_type")
    @ApiModelProperty("操作类型: 1 新增 2 修改 3 删除")
    private Integer operateType;

    /**
     * 操作详情（字段级多行：字段名：前值 → 后值）
     */
    @TableField("operate_detail")
    @ApiModelProperty("操作详情(字段级多行:字段名:前值 → 后值)")
    private String operateDetail;

    /**
     * 操作原因（取消/驳回原因，其他为空）
     */
    @TableField("operate_reason")
    @ApiModelProperty("操作原因(取消/驳回原因,其他为空)")
    private String operateReason;

    /**
     * 操作时间
     */
    @TableField("operate_time")
    @ApiModelProperty("操作时间")
    private Date operateTime;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
