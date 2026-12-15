package com.huake.erp.model.edm.vo;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.edm.entity.BomEnquiryContactInfo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
public class BomEnquiryUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7050347607480530327L;

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "询盘编号")
    private String enquiryCode;

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "所属国家id")
    private Long countryId;

    @ApiModelProperty(value = "国家名称")
    private String countryName;

    @ApiModelProperty(value = "客户来源 (来源辅助资料)")
    private Long customerSource;

    @ApiModelProperty(value = "客户来源")
    private String customerSourceType;

    @ApiModelProperty(value = "客户来源")
    private String customerSourceName;

    @ApiModelProperty(value = "联系人id")
    private Long contactId;

    @ApiModelProperty(value = "联系人")
    private String contactName;

    @ApiModelProperty(value = "联系人性别 0男1女2未知")
    private String contactSex;

    @ApiModelProperty(value = "职务")
    private String contactPost;

    @ApiModelProperty(value = "常用邮箱")
    @Size(message = "{Size.BomEnquiryUpsertVo.commonMail}", max = 255)
    @Email(message = "{Email.BomEnquiryUpsertVo.commonMail}")
    private String commonMail;

    @ApiModelProperty(value = "询盘内容")
    private String inquiryContent;

    @ApiModelProperty(value = "分发人id")
    private Long dispenserId;

    @ApiModelProperty(value = "分发人名称")
    private String dispenserName;

    @ApiModelProperty(value = "租户id")
    private Long orgId;

    /**
     * 联系方式详情集合
     */
    @ApiModelProperty("联系方式详情集合")
    private List<BomEnquiryContactInfo> contactTypeList = CollUtil.newArrayList();

    private BizFileReq fileReq;
}
