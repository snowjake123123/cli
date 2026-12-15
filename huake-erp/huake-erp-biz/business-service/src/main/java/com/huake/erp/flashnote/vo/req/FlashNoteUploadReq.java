package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 新建 AI 云记的信息（录音上传、直传后提交共用）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("新建 AI 云记")
public class FlashNoteUploadReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("标题（不填由纪要主题代替）")
    private String title;

    @ApiModelProperty("来源：GLOBAL/BOARD/MEETING/MOBILE")
    private String source = "GLOBAL";

    @ApiModelProperty("从业务详情发起时的业务类型")
    private String contextType;

    @ApiModelProperty("从业务详情发起时的业务对象 id（必须在当前用户的数据权限范围内，名称以库里的为准）")
    private Long contextId;

    @ApiModelProperty("本次录音提交的分段总数")
    private Integer partCount;

    @ApiModelProperty("录音时长（秒）")
    private Integer durationSec = 0;

    @ApiModelProperty("兼容旧版会议名单参数，会议参会权限由会议模块实时校验")
    private List<Long> participantUserIds;

    @ApiModelProperty("参与者姓名，与 participantUserIds 一一对应")
    private List<String> participantNames;

    @ApiModelProperty("边录边转会话 ID（用于将边录边转消耗的积分归集到本条云记，可选）")
    private String recordingId;
}
