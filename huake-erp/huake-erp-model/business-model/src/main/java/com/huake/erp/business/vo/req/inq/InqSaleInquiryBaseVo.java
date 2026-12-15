package com.huake.erp.business.vo.req.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiry;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单产品基础信息
 *
 * @author heyangyang
 * @since 2026-01-10
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class InqSaleInquiryBaseVo extends InqSaleInquiry implements Serializable {

    @ApiModelProperty("参与人id集合")
    @NotEmpty(message = "{NotEmpty.InqSaleInquiryBaseVo.participantByList}")
    private List<Long> participantByList;
}
