package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizInquiryResult;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售询价单详情页询价结果响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单详情页询价结果响应实体类")
public class BizInquiryResultRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -6472670802837448618L;

    @ApiModelProperty("询价单ID")
    private Long inquiryId;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品数量")
    private String pdNumber;

    @ApiModelProperty("报价时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationTime;

    @ApiModelProperty("询价结果")
    private List<BizInquiryResult> inquiryResults;

}
