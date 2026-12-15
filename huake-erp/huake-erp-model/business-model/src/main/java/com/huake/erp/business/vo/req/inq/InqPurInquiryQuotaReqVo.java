package com.huake.erp.business.vo.req.inq;

import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductDetailRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 报价入参
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@ApiModel(value = "InqPurInquiryQuotaReqVo", description = "报价入参")
public class InqPurInquiryQuotaReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    
    @ApiModelProperty(value = "询价单id")
    private Long inquiryId;
    
    @ApiModelProperty(value = "是否报价全部产品")
    private Boolean isAll;
    
    @ApiModelProperty(value = "报价产品信息")
    private List<InqPurInquiryProductDetailRespVo> products;

    /**
     * 新协议只提交本次发布的本人可操作报价主键，服务端从锁后资料组装内容。
     */
    @ApiModelProperty(value = "本次发布报价主键，新协议优先使用")
    private List<Long> quotationIds;

}
