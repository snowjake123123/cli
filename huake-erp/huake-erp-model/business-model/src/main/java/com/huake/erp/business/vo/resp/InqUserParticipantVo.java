package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 用户参与人关系响应VO
 *
 * @author 杨海生
 * @since 2026-01-15
 */
@Getter
@Setter
@ToString
@ApiModel("用户参与人关系响应VO")
public class InqUserParticipantVo {

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "参与人列表")
    private List<ParticipantInfo> participants;

    /**
     * 参与人信息
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("参与人信息")
    public static class ParticipantInfo {

        @ApiModelProperty(value = "参与人id")
        private Long participantId;

        @ApiModelProperty(value = "参与人名称")
        private String participantName;
    }
}
