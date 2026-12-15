package com.huake.erp.flashnote.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 录音页的积分：企业余额、本次预计消耗、够不够录完后整理。用 Integer 而不是 Long：ERP 把 Long 序列化成字符串，前端要拿它们比大小
 *
 * @author ai
 * @since 2026-11-20
 */
@Data
@ApiModel("AI 云记积分")
public class FlashNotePointsResp implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("企业剩余积分；AI 平台暂时查不到时为空")
    private Integer balance;

    @ApiModelProperty("按传入时长（向上取整分钟）预计消耗（转写 + 纪要）；没传时长或查不到时为空")
    private Integer estimate;

    @ApiModelProperty("余额不够录完后整理这么长的录音（整段转写 + 纪要）；没传时长或查不到时为空")
    private Boolean finalShort;
}
