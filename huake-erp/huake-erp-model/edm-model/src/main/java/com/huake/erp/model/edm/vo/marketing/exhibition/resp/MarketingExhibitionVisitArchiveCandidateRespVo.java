package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 拜访记录档案匹配候选返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("拜访记录档案匹配候选返参")
public class MarketingExhibitionVisitArchiveCandidateRespVo {

    @ApiModelProperty("匹配公司名称")
    private String companyName;

    @ApiModelProperty("档案类型，BizSourceBillTypeEnum：58客户、59供货商、60承运商、61服务商")
    private Integer archiveType;

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案编号")
    private String archiveCode;

    @ApiModelProperty("档案名称")
    private String archiveName;
}
