package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 参与人修改
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("参与人修改")
public class InqSaleInquiryParticipantVo extends InqSaleInquiryBaseEditVo implements Serializable {

    @ApiModelProperty("参与人id集合")
    private List<Long> participantByList;


}
