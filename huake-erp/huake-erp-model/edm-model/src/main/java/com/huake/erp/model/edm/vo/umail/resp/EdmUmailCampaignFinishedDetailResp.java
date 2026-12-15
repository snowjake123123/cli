package com.huake.erp.model.edm.vo.umail.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 已结束邮件营销活动详情响应
 *
 * @author 杨海生
 * @since 2026-04-02
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignFinishedDetailResp", description = "已结束邮件营销活动详情响应")
public class EdmUmailCampaignFinishedDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 7324766512304987123L;

    @ApiModelProperty("活动ID")
    private Long id;

    @ApiModelProperty("活动编号")
    private String code;

    @ApiModelProperty("活动名称")
    private String name;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createByName;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("收件人类型：1客群 2自定义")
    private Integer recipientType;

    @ApiModelProperty("收件人总数")
    private Long recipientCount;

    @ApiModelProperty("预估消耗营销点数")
    private Long estimatedCost;
    
    @ApiModelProperty("目标客群")
    private String targetGroupName;

    @ApiModelProperty("活动统计信息")
    private EdmUmailCampaignStat stat;

    @ApiModelProperty("邮件内容列表（含模板信息与统计）")
    private List<EdmUmailCampaignTemplateStatItem> templateStats;
}
