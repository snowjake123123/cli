package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 面谈签字确认记录整体响应（双方节点姓名/头像 + 全部动作记录，未签方节点身份取自任务冗余）
 *
 * @author 杨海生
 * @since 2026-09-19
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkSignRecordListRespVo", description = "面谈签字确认记录整体响应")
public class HrTalkSignRecordListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 全部动作记录（提交确认/签字/驳回留痕，按操作时间正序） */
    @ApiModelProperty("全部动作记录（提交确认/签字/驳回留痕，按操作时间正序）")
    private List<HrTalkSignRecordRespVo> records;

    /** 任务状态: 1 待面谈 2 进行中 3 待确认 4 已完成 5 已取消（前端据此切换提示条与未签节点文案） */
    @ApiModelProperty("任务状态: 1 待面谈 2 进行中 3 待确认 4 已完成 5 已取消")
    private Integer talkStatus;

    /** 被面谈人姓名 */
    @ApiModelProperty("被面谈人姓名")
    private String intervieweeName;

    /** 主谈人姓名 */
    @ApiModelProperty("主谈人姓名")
    private String interviewerName;

    /** 被面谈人账号头像访问路径(未设置头像为空，前端回落默认头像) */
    @ApiModelProperty("被面谈人账号头像访问路径(未设置头像为空，前端回落默认头像)")
    private String intervieweeAvatar;

    /** 主谈人账号头像访问路径(未设置头像为空，前端回落默认头像) */
    @ApiModelProperty("主谈人账号头像访问路径(未设置头像为空，前端回落默认头像)")
    private String interviewerAvatar;
}
