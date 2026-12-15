package com.huake.erp.model.edm.vo;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.edm.entity.BomEnquiryContactInfo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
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
public class BomEnquiryCheckVo implements Serializable {


    @Serial
    private static final long serialVersionUID = -1148114714873127000L;


    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    @NotBlank(message = "{NotBlank.BomEnquiryCheckVo.customerName}")
    private String customerName;

    @ApiModelProperty(value = "所属国家id")
    private Long countryId;

    @ApiModelProperty(value = "国家名称")
    @NotBlank(message = "{NotBlank.BomEnquiryCheckVo.countryName}")
    private String countryName;

    @ApiModelProperty(value = "客户来源 (来源辅助资料)")
    private Long customerSource;

    @ApiModelProperty(value = "客户来源")
    @NotBlank(message = "{NotBlank.BomEnquiryCheckVo.customerSourceType}")
    private String customerSourceType;

    @ApiModelProperty(value = "客户来源")
    @NotBlank(message = "{NotBlank.BomEnquiryCheckVo.customerSourceName}")
    private String customerSourceName;

    @ApiModelProperty(value = "联系人")
    private Long contactId;

    @ApiModelProperty(value = "联系人")
    @NotBlank(message = "{NotBlank.BomEnquiryCheckVo.contactName}")
    private String contactName;

    @ApiModelProperty(value = "联系人性别 0男1女2未知")
    private Integer contactSex;

    @ApiModelProperty(value = "职务")
    private String contactPost;

    @ApiModelProperty(value = "常用邮箱")
    @Size(message = "{Size.BomEnquiryCheckVo.commonMail}", max = 255)
    @Email(message = "{Email.BomEnquiryCheckVo.commonMail}")
    private String commonMail;

    @ApiModelProperty(value = "租户id")
    private Long orgId;

    /**
     * 联系方式详情集合
     */
    @ApiModelProperty("联系方式详情集合")
    private List<BomEnquiryContactInfo> contactTypeList = CollUtil.newArrayList();

}
