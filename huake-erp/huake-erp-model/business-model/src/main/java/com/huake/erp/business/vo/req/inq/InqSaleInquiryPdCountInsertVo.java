package com.huake.erp.business.vo.req.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 产品数量信息保存
 *
 * @author heyangyang
 * @since 2026-01-13
 */

@Getter
@Setter
public class InqSaleInquiryPdCountInsertVo implements Serializable {

    @ApiModelProperty("产品id")
    private Long inquiryProductId;

    /**
     * 本次新增的需求数量，归属由服务端设置。
     */
    @ApiModelProperty("单位以及数量集合")
    private InqSaleInquiryPdCount pdCount;


}
