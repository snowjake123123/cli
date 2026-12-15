package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件营销-活动任务 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_campaign_task")
@ApiModel(value = "EdmUmailCampaignTask", description = "邮件营销-活动任务")
public class EdmUmailCampaignTask implements Serializable {

    @Serial
    private static final long serialVersionUID = 4315790527817888860L;


    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("活动ID")
    private Long campaignId;

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("客群ID，自定义收件人为空")
    private Long groupId;

    @ApiModelProperty("UMail联系人分类ID（活动启动时创建）")
    private Long umailListId;

    @ApiModelProperty("UMail模板ID")
    private Long umailTplId;

    @ApiModelProperty("UMail任务ID")
    private Long umailTaskId;

    @ApiModelProperty("UMail任务批次号")
    private String taskIdent;

    @ApiModelProperty("任务状态")
    private Integer sendStatus;

    @ApiModelProperty("本地任务状态：0待处理 1处理中 2已暂停 3已完成 4已终止")
    private Integer localStatus;

    @ApiModelProperty("本地分发异常次数")
    private Integer dispatchExceptionCount = 0;

    @ApiModelProperty("最近一次本地分发异常信息")
    private String dispatchErrorMsg;

    @ApiModelProperty("智能优选批次号")
    private Integer batchNo;

    @ApiModelProperty("收件人切片开始下标（从0开始，含）")
    private Integer memberStartIndex;

    @ApiModelProperty("收件人切片结束下标（从0开始，不含）")
    private Integer memberEndIndex;

    @ApiModelProperty("计划发送数")
    private Integer planCount;

    @ApiModelProperty("UMail过滤后的真实待发人数")
    private Long realRecipientCount;

    @ApiModelProperty("UMail统计出的真实模板大小(KB)")
    private Long templateSizeKb;

    @ApiModelProperty("单封邮件营销点数")
    private Integer pointsPerMail;

    @ApiModelProperty("任务冻结营销点数")
    private Long reservedCost;

    @ApiModelProperty("任务最终实际扣点数")
    private Long actualCost;

    @ApiModelProperty("任务返点数")
    private Long rebateCost;

    @ApiModelProperty("结算状态")
    private Integer billingStatus;

    @ApiModelProperty("结算时间")
    private Date billingTime;

    @ApiModelProperty("结算异常信息")
    private String billingErrorMsg;

    @ApiModelProperty("发送数")
    private Integer sendCount;

    @ApiModelProperty("成功数")
    private Integer successCount;

    @ApiModelProperty("打开数")
    private Integer openCount;

    @ApiModelProperty("点击数")
    private Integer clickCount;

    @ApiModelProperty("订阅数量")
    private Integer subCount;

    @ApiModelProperty("退订数")
    private Integer unsubCount;

    @ApiModelProperty("无效数")
    private Integer invalidCount;

    @ApiModelProperty("投诉数")
    private Integer complainCount;

    @ApiModelProperty("最后同步时间")
    private Date lastSyncTime;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableLogic
    private Integer deleteFlag = 0;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
