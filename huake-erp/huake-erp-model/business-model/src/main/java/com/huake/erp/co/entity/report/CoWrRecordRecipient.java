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
 * 工作报告中心-报告收件人（应读/应审 + 已读/审阅状态，仅当前版本有效）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_record_recipient")
@ApiModel(value = "CoWrRecordRecipient对象", description = "工作报告中心-报告收件人")
@Setter
@Getter
public class CoWrRecordRecipient extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 收件人ID
     */
    @TableId(value = "recipient_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("收件人ID")
    private Long recipientId;

    /**
     * 版本ID
     */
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
     * 收件人用户ID
     */
    @ApiModelProperty("收件人用户ID")
    private Long userId;

    /**
     * 收件人姓名
     */
    @ApiModelProperty("收件人姓名")
    private String userName;

    /**
     * 身份：1负责审阅 2接收 3抄送
     */
    @ApiModelProperty("身份 1负责审阅 2接收 3抄送")
    private Integer identity;

    /**
     * 汇报链顺序（identity=1/2）
     */
    @ApiModelProperty("汇报链顺序")
    private Integer seq;

    /**
     * 是否已读：0否 1是
     */
    @TableField("read_flag")
    @ApiModelProperty("是否已读 0否 1是")
    private Boolean readFlag;

    /**
     * 首次已读时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("首次已读时间")
    private Date firstReadTime;

    /**
     * 是否已审阅：0否 1是（仅 identity=1）
     */
    @TableField("review_flag")
    @ApiModelProperty("是否已审阅 0否 1是")
    private Boolean reviewFlag;

    /**
     * 审阅时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("审阅时间")
    private Date reviewTime;

    /**
     * 审阅动态ID
     */
    @ApiModelProperty("审阅动态ID")
    private Long reviewActivityId;

    /**
     * 解析快照（岗位/部门/与汇报人关系）
     */
    @ApiModelProperty("解析快照")
    private String relationSnapshot;
}
