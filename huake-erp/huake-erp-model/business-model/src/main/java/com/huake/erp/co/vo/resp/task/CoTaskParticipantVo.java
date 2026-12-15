package com.huake.erp.co.vo.resp.task;

import com.huake.erp.co.entity.CoTaskManage;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 任务参与人Vo
 *
 * @author lw
 * @date 2024/10/30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoTaskParticipantVo", description = "任务参与人Vo")
public class CoTaskParticipantVo extends CoTaskManage implements Serializable {

    /**
     * 参与人/或者负责人id
     */
    @ApiModelProperty("参与人id")
    private Long userId;

    /**
     * 参与人/或者负责人名称
     */
    @ApiModelProperty("参与人名称")
    private String userName;

    /**
     * 参与人类型 0：参与人 1：抄送人 2负责人
     */
    @ApiModelProperty("参与人类型 0：参与人 1：抄送人 2负责人")
    private Integer type;

}
