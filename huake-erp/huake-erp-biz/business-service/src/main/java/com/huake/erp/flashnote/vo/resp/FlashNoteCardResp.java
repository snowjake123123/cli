package com.huake.erp.flashnote.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * AI 云记列表卡片
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("AI 云记卡片")
public class FlashNoteCardResp implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("当前用户可打开云记详情")
    private Boolean viewable;
    @ApiModelProperty("当前用户可编辑云记")
    private Boolean editable;
    @ApiModelProperty("当前账号可对本人记录改标题或删除")
    private Boolean owner;
    @ApiModelProperty("当前用户可重试或重新生成纪要")
    private Boolean retryable;
    @ApiModelProperty("RETRANSCRIBE / RESUMMARIZE，不能重试时为空")
    private String retryAction;

    @ApiModelProperty("AI 云记id")
    private Long noteId;

    @ApiModelProperty("标题")
    private String title;

    @ApiModelProperty("处理阶段：EXTRACTING/SUBMITTING/TRANSCRIBING/TRANSCRIBED 为处理中，SUMMARIZED 完成，FAILED 失败")
    private String status;

    @ApiModelProperty("处理阶段名称")
    private String statusName;

    @ApiModelProperty("失败原因（失败时有值）")
    private String failReason;

    @ApiModelProperty("时长（秒）")
    private Integer durationSec;

    @ApiModelProperty("纪要主题")
    private String topic;

    @ApiModelProperty("纪要摘要")
    private String summary;

    @ApiModelProperty("要点")
    private List<String> keyPoints;

    @ApiModelProperty("待办")
    private List<FlashNoteDetailResp.TodoItem> todos;

    @ApiModelProperty("待办数")
    private Integer todoCount;

    @ApiModelProperty("录音时所在的业务")
    private String contextType;

    @ApiModelProperty("录音时所在的业务名称")
    private String contextTypeName;

    @ApiModelProperty("录音时所在的业务对象名称")
    private String contextName;

    @ApiModelProperty("已关联的业务对象数")
    private Integer relationCount;

    @ApiModelProperty("记录人")
    private String createName;

    @ApiModelProperty("记录时间 yyyy-MM-dd HH:mm:ss")
    private String createTime;

    @ApiModelProperty("录音是否已清理")
    private Boolean audioCleaned;

    @ApiModelProperty("转写是否已清理")
    private Boolean textCleaned;

    @ApiModelProperty("录音是否还能播放")
    private Boolean audioAvailable;

    @ApiModelProperty("录音还剩多少天到期（不清理为 -1）")
    private Long audioRemainDays;

    @ApiModelProperty("录音到期日 yyyy-MM-dd")
    private String audioExpireDate;
}
