package com.huake.erp.flashnote.vo.resp;

import com.huake.erp.flashnote.entity.FlashNoteRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * AI 云记详情。只返回界面要用的字段：录音的 OSS key、转写任务号、声纹特征这些内部数据不出接口。
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("AI 云记详情")
public class FlashNoteDetailResp implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("云记")
    private Note note;

    @ApiModelProperty("纪要主题")
    private String topic;

    @ApiModelProperty("纪要摘要")
    private String summary;

    @ApiModelProperty("要点")
    private List<String> keyPoints;

    @ApiModelProperty("待办")
    private List<TodoItem> todos;

    @ApiModelProperty("逐字稿（已清理时为空）")
    private List<Segment> transcripts;

    @ApiModelProperty("说话人")
    private List<Speaker> speakers;

    @ApiModelProperty("关联的业务对象")
    private List<FlashNoteRelation> relations;

    @ApiModelProperty("录音是否还能播放")
    private Boolean audioAvailable;

    @ApiModelProperty("逐字稿是否还在")
    private Boolean textAvailable;

    @ApiModelProperty("录音播放地址：限时有效，支持拖动进度；每次打开详情重新签发")
    private String audioUrl;

    /**
     * 云记本身
     */
    @Data
    public static class Note implements Serializable {
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("AI 云记id")
        private Long noteId;

        @ApiModelProperty("标题")
        private String title;

        @ApiModelProperty("处理阶段")
        private String status;

        @ApiModelProperty("处理阶段名称")
        private String statusName;

        @ApiModelProperty("失败原因（失败时有值）")
        private String failReason;

        @ApiModelProperty("时长（秒）")
        private Integer durationSec;

        @ApiModelProperty("记录人")
        private String createName;

        @ApiModelProperty("记录时间 yyyy-MM-dd HH:mm:ss")
        private String createTime;

        @ApiModelProperty("录音是否已清理")
        private Boolean audioCleaned;

        @ApiModelProperty("转写是否已清理")
        private Boolean textCleaned;

        @ApiModelProperty("已消耗积分（转写、纪要、重新生成、智能顾问）；AI 平台暂时查不到时为空")
        private Integer pointsUsed;

        @ApiModelProperty("当前用户能不能改这条云记（关联、改说话人、重新生成）")
        private Boolean editable;

        @ApiModelProperty("是不是当前用户记录的（只有本人能改标题、删除）")
        private Boolean owner;

        @ApiModelProperty("当前账号可重试或重新生成纪要")
        private Boolean retryable;

        @ApiModelProperty("重试动作 RETRANSCRIBE / RESUMMARIZE")
        private String retryAction;
    }

    /**
     * 逐字稿的一句
     */
    @Data
    public static class Segment implements Serializable {
        private static final long serialVersionUID = 1L;
        private Integer seq;
        private String speakerKey;
        private String speakerDisplay;
        private Integer startMs;
        private Integer endMs;
        private String content;
    }

    /**
     * 说话人
     */
    @Data
    public static class Speaker implements Serializable {
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("编号（发言人N）")
        private String speakerKey;

        @ApiModelProperty("显示名")
        private String displayName;

        @ApiModelProperty("绑定的系统用户 id；外部人员或未识别时为空")
        private Long userId;

        @ApiModelProperty("INTERNAL 内部员工 / EXTERNAL 外部人员 / UNKNOWN 未识别")
        private String speakerType;
    }

    /**
     * 待办
     */
    @Data
    public static class TodoItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private String content;
        private String owner;
        private String deadline;
    }
}
