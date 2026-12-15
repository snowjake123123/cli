package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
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
 * 销售询价单信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单信息实体类（cu）")
public class BizSaleInquirySheetVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 838382266010957618L;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("咨询状态 1-咨询中 3-已结束")
    private Integer sheetStatus;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("新增接收人")
    private List<Long> addReceivedList;

    @ApiModelProperty("删除接收人")
    private List<Long> delReceivedList;

    @ApiModelProperty("接收人姓名")
    private String receiveName;

    @ApiModelProperty("需求描述")
    private String needDescription;

    @ApiModelProperty("新增和修改的询价产品集合")
    private List<BizSaleInquiryProduct> addAndEditProductList;

    @ApiModelProperty("删除的询价产品集合")
    private List<Long> deleteProductIds;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("询价人id(制单人id)")
    private Long preparedBy;

    @ApiModelProperty("询价人名称(制单人名称)")
    private String preparedName;

    @ApiModelProperty("交期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leadTime;
}
