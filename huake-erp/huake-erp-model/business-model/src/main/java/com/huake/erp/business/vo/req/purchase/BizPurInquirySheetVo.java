package com.huake.erp.business.vo.req.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.model.system.vo.req.BizFileReq;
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
 * 采购询价单入参vo
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Getter
@Setter
@ToString
@ApiModel("采购询价单入参vo")
public class BizPurInquirySheetVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 838382266010957618L;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @ApiModelProperty("报价状态")
    private Integer quotationStatus;

    @ApiModelProperty("新增参与人")
    private List<Long> addReceivedList;

    @ApiModelProperty("删除参与人")
    private List<Long> delReceivedList;

    @ApiModelProperty("参与人姓名")
    private String receiveName;

    @ApiModelProperty("协作人")
    private Long cooperationBy;

    @ApiModelProperty("询价人/制单人")
    private Long preparedBy;

    @ApiModelProperty("询价人/制单人姓名")
    private String preparedName;

    @ApiModelProperty("备注")
    private String needDescription;

    @ApiModelProperty("来源")
    private Integer source;

    @ApiModelProperty("询价产品集合")
    private List<BizPurInquiryProductSpu> productSpuList;

    @ApiModelProperty("删除的询价产品spuID集合")
    private List<Long> deletePurInquiryProductIds;

    @ApiModelProperty("删除的询价产品skuID集合")
    private List<Long> deletePurInquiryProductSkuIds;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

}
