package com.huake.erp.edm.entity;

import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "EdmEmailCampaign", description = "邮件营销创建类")
public class EdmEmailCampaignVo extends BaseModel {
    private static final long serialVersionUID = -68368434248733904L;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty("主键ID")
    private Long id;
    /**
     * 邮件营销活动名称
     */
    @ApiModelProperty("邮件营销活动名称")
    private String name;
    /**
     * 邮件主题
     */
    @ApiModelProperty("邮件主题")
    private String subject;
    /**
     * 邮件内容
     */
    @ApiModelProperty("邮件内容")
    private String content;
    /**
     * 签名内容
     */
    @ApiModelProperty("签名内容")
    private String signaturesContent;
    /**
     * email集合
     */
    @ApiModelProperty("email集合")
    private List<String> emails;
    /**
     * 客群列表ID集合
     */
    @ApiModelProperty("客群列表ID集合")
    private List<Long> groupIds;
    /**
     * 客群列表ID
     */
    @ApiModelProperty("客群列表ID")
    private Long groupId;
    /**
     * 发件人ID
     */
    @ApiModelProperty("发件人ID")
    private Long senderId;
    /**
     * 回复邮箱ID
     */
    @ApiModelProperty("回复邮箱ID")
    private Long replyId;
    /**
     * 发件人昵称
     */
    @ApiModelProperty("发件人昵称")
    private String senderName;
    /**
     * 发件人邮箱
     */
    @ApiModelProperty("发件人邮箱")
    private String senderAddress;
    /**
     * 回复邮箱
     */
    @ApiModelProperty("回复邮箱")
    private String replyAddress;
    /**
     * 发送时间选择
     */
    @ApiModelProperty("发送时间选择 (0: 立即发送， 1: 定时发送)")
    private Integer sendTimeType;
    /**
     * 最新反馈
     */
    @ApiModelProperty("最新反馈")
    private String lastReply;
    /**
     * 发送状态 (0: 草稿箱， 1: 进行中， 2: 已完成)
     */
    @ApiModelProperty("发送状态 (0: 草稿箱， 1: 进行中， 2: 已完成)")
    private Integer sendStatus;
    /**
     * 当地时间
     */
    @ApiModelProperty("当地时间")
    private String sendTime;
    /**
     * 时区
     */
    @ApiModelProperty("时区")
    private String timeZone;

    /**
     * 发送数
     */
    @ApiModelProperty("发送数")
    private Integer sendNum;
    /**
     * 送达数
     */
    @ApiModelProperty("送达数")
    private Integer arriveNum;
    /**
     * 打开数
     */
    @ApiModelProperty("打开数")
    private Integer openNum;
    /**
     * 点击数
     */
    @ApiModelProperty("点击数")
    private Integer clickNum;
    /**
     * 探针数
     */
    @ApiModelProperty("探针数")
    private Integer probeNum;

    @ApiModelProperty("新增文件信息 objType = 24")
    private BizFileReq fileReq;

    @ApiModelProperty("查询文件信息")
    private List<BizFileResp> fileResp;
}
