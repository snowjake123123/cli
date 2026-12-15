package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 把云记里的说话人登记进声纹库
 *
 * @author kian
 * @since 2026-11-20
 */
@Data
@ApiModel("把云记里的说话人登记进声纹库")
public class FlashNoteSpeakerVoiceprintReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("AI 云记id")
    private Long noteId;

    @ApiModelProperty("说话人编号（发言人N）")
    private String speakerKey;

    @ApiModelProperty("要登记给的内部员工（这个说话人当前绑定的账号）；外部人员为空")
    private Long userId;

    @ApiModelProperty("要登记给的外部人员姓名（这个说话人当前的显示名）；选了 userId 时不填")
    private String userName;
}
