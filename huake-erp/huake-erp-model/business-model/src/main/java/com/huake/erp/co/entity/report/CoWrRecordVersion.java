package com.huake.erp.co.entity.report;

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

import java.io.Serial;
import java.util.Date;

/**
 * 工作报告中心-报告提交版本（不可变快照）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_record_version")
@ApiModel(value = "CoWrRecordVersion对象", description = "工作报告中心-报告提交版本")
@Setter
@Getter
public class CoWrRecordVersion extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本ID
     */
    @TableId(value = "version_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("版本ID")
    private Long versionId;

    /**
     * 报告ID
     */
    @ApiModelProperty("报告ID")
    private Long recordId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 版本号
     */
    @ApiModelProperty("版本号")
    private Integer versionNo;

    /**
     * 版本状态：2已提交 3已撤回 4已退回 5已归档
     */
    @ApiModelProperty("版本状态 2已提交 3已撤回 4已退回 5已归档")
    private Integer versionStatus;

    /**
     * 模板字段值（JSON；富文本为 HTML）
     */
    @ApiModelProperty("模板字段值JSON")
    private String contentJson;

    /**
     * 快照（规则版本/模板版本/汇报链/规则抄送/追加抄送）
     */
    @ApiModelProperty("快照JSON")
    private String snapshotJson;

    /**
     * 提交时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitTime;

    /**
     * 应审阅人数
     */
    @ApiModelProperty("应审阅人数")
    private Integer reviewTotal;

    /**
     * 已审阅人数
     */
    @ApiModelProperty("已审阅人数")
    private Integer reviewDone;

    /**
     * 该版本是否逾期提交：0否 1是
     */
    @TableField("is_late")
    @ApiModelProperty("该版本是否逾期提交 0否 1是")
    private Boolean isLate;
}
