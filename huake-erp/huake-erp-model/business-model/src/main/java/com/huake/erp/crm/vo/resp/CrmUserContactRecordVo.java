package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 用户跟进数据
 *
 * @author heyangyang
 * @since 2023-12-14
 */
@Getter
@Setter
@ApiModel(value = "CrmUserContactRecordVo", description = "CrmUserContactRecordVo")
public class CrmUserContactRecordVo implements Serializable {
    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("跟进方式Id")
    private String followUpModeId;

    @ApiModelProperty("客户成交状态")
    private String dealStatus;

    @ApiModelProperty("客户id")
    private Long customerId;
}
