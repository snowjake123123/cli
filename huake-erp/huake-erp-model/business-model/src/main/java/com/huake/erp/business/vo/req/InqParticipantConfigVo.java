package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 询价单参与人配置请求VO
 *
 * @author 杨海生
 * @since 2026-01-12
 */
@Getter
@Setter
@ToString
@ApiModel("询价单参与人配置请求VO")
public class InqParticipantConfigVo {

    @ApiModelProperty(value = "用户id列表（销售询价人）")
    private List<Long> userIds;

    @ApiModelProperty(value = "参与人id列表")
    private List<Long> participantIds;
}
