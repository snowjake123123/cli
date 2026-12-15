package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * 销售询价单详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单详情响应实体类")
public class BizSaleInquirySheetRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2975933047884421606L;

    @ApiModelProperty("询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("成交状态")
    private String dealStatus;

    @ApiModelProperty("成交状态值")
    private String dealStatusName;

    @ApiModelProperty("客户类型")
    private String customerType;

    @ApiModelProperty("客户类型名称")
    private String customerTypeName;

    @ApiModelProperty("业务类型名称")
    private String businessName;

    @ApiModelProperty("跟进状态")
    private String traceStatus;

    @ApiModelProperty("跟进状态值")
    private String traceStatusName;

    @ApiModelProperty("客户等级")
    private String customerLevel;

    @ApiModelProperty("接收人")
    private List<BizSaleInquirySheetReceiveRespVo> receivedByList;

    @ApiModelProperty("询价产品")
    private String inquiryProductId;

    @ApiModelProperty("询价产品信息集合")
    private List<BizSaleInquiryProduct> inquiryProductList;

    @ApiModelProperty("需求描述")
    private String needDescription;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("询价群组id")
    private Long chatGroupId;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty("单据查看状态[true:客户名称可见 false:客户名称不可见]")
    private Boolean lookCustomerName;

    private String chargeUserIds;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("询价人id(制单人id)")
    private Long preparedBy;

    @ApiModelProperty("询价人名称(制单人名称)")
    private String preparedName;

    @ApiModelProperty("交期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leadTime;

    @ApiModelProperty("报价次数")
    private Integer quotationTimes;

    @ApiModelProperty("是否存在附件")
    private Boolean isExistFile;

    @ApiModelProperty("询价结果")
    private List<BizInquiryResultRespVO> inquiryResultRespVOS;
}
