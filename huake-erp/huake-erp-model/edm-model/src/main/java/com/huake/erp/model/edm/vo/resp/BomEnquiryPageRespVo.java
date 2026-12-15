package com.huake.erp.model.edm.vo.resp;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.edm.entity.BomEnquiryContactInfo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-29
 */
@Getter
@Setter
public class BomEnquiryPageRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4719533885675877403L;

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "询盘编号")
    private String enquiryCode;

    @ApiModelProperty(value = "询盘状态")
    private Integer enquiryStatus;

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "原始客户id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "国家名称")
    private String countryName;

    @ApiModelProperty(value = "客户来源")
    private String customerSourceName;

    @ApiModelProperty(value = "处理进展 0 未建档 1 已建档 2 已跟进 3 已报价 4 已成交")
    private Long treatmentProgress;

    @ApiModelProperty(value = "档案编号")
    private String customerCode;

    @ApiModelProperty(value = "联系人id")
    private Long contactId;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "联系人性别 0男1女2未知")
    private String contactSex;

    @ApiModelProperty(value = "职务")
    private String contactPost;

    @ApiModelProperty(value = "常用邮箱")
    private String commonMail;

    @ApiModelProperty("联系方式详情集合")
    private List<BomEnquiryContactInfo> contactTypeList = CollUtil.newArrayList();

    @ApiModelProperty(value = "分发记录")
    private Boolean hasRecodes;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "被分发人id")
    private Long recipientId;

    @ApiModelProperty(value = "最后一次分发时间")
    private Date handoverTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;
}
