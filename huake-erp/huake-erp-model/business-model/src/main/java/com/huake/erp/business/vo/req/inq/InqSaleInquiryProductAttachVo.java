package com.huake.erp.business.vo.req.inq;


import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 销售询价单产品基础信息
 *
 * @author heyangyang
 * @since 2026-01-10
 */

@Getter
@Setter
@ToString(callSuper = true)
public class InqSaleInquiryProductAttachVo implements Serializable {

    @ApiModelProperty("产品id")
    private Long id;

    @ApiModelProperty("上传的附件以及正文附件处理")
    private BizFileReq fileAttachment;

    @ApiModelProperty("产品图片")
    private BizFileReq pdImgFileReq;

    @ApiModelProperty("客户图片")
    private BizFileReq customerImgFileReq;

}
