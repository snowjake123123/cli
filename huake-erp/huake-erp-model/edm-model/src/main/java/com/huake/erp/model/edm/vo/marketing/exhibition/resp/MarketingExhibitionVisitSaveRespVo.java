package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 拜访记录保存返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("拜访记录保存返参")
public class MarketingExhibitionVisitSaveRespVo {

    @ApiModelProperty("拜访记录ID")
    private Long id;

    @ApiModelProperty("归档状态：0未建档，1已建档")
    private Integer archiveStatus;

    @ApiModelProperty("档案类型，BizSourceBillTypeEnum：58客户、59供货商、60承运商、61服务商")
    private Integer archiveType;

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案名称")
    private String archiveName;

    @ApiModelProperty("候选档案列表")
    private List<MarketingExhibitionVisitArchiveCandidateRespVo> candidateList;

    /**
     * 保存后是否需要弹窗领取：true 表示公司名已建客户档案且该客户在公海中。
     */
    @ApiModelProperty("保存后是否需要弹窗领取：true 表示公司名已建客户档案且该客户在公海中")
    private Boolean needClaim;

    /**
     * 命中的客户档案ID，前端领取时传入该ID；未命中时为空。
     */
    @ApiModelProperty("命中的客户档案ID，前端领取时传入该ID")
    private Long customerId;
}
