package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 邮件营销-活动统计 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_campaign_stat")
@ApiModel(value = "EdmUmailCampaignStat", description = "邮件营销-活动统计")
public class EdmUmailCampaignStat implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("活动ID（主键）")
    @TableId(type = IdType.ASSIGN_ID)
    private Long campaignId;

    @ApiModelProperty("发送数")
    private Integer sendCount;

    @ApiModelProperty("送达数")
    private Integer successCount;

    @ApiModelProperty("成功率")
    private BigDecimal successRate;

    @ApiModelProperty("打开数")
    private Integer openCount;

    @ApiModelProperty("打开率")
    private BigDecimal openRate;

    @ApiModelProperty("点击数")
    private Integer clickCount;

    @ApiModelProperty("点击率")
    private BigDecimal clickRate;

    @ApiModelProperty("订阅数")
    private Integer subCount;

    @ApiModelProperty("退订数")
    private Integer unsubCount;

    @ApiModelProperty("退订率")
    private BigDecimal unsubRate;

    @ApiModelProperty("无效数")
    private Integer invalidCount;

    @ApiModelProperty("投诉数")
    private Integer complainCount;

    @ApiModelProperty("发送进度(百分比)")
    private Integer progress;

    @ApiModelProperty("错误数")
    private Integer errorCount;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("统计时间")
    private Date statTime;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableLogic
    private Integer deleteFlag = 0;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}
