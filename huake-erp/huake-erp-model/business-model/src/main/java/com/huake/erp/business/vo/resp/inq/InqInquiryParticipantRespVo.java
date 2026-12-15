package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 采购询价详情所需字段，避免暴露持久化实体。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "采购询价详情")
public class InqInquiryParticipantRespVo {

    /**
     * 参与人主键。
     */
    @ApiModelProperty(value = "参与人主键")
    private Long userId;

    /**
     * 参与人姓名。
     */
    @ApiModelProperty(value = "参与人姓名")
    private String userName;

}
