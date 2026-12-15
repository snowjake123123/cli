package com.huake.erp.model.system.vo.req;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.Date;
import java.util.List;

/**
 * 品牌信息表(SysBrand)新增视图类
 *
 * @author kimi
 * @since 2022-11-18
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysBrandVo", description = "SysBrandVo对象")
public class SysBrandVo {
    /**
     * 品牌id
     */
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysBrandVo.brandId}")
    @ApiModelProperty("品牌的id")
    private Long brandId;
    /**
     * 品牌中文名称
     */
    @NotBlank(message = "{NotBlank.SysBrandVo.brandNameCn}")
    @ApiModelProperty("品牌中文名称")
    @Size(message = "{Size.SysBrandVo.brandNameCn}", max = 50)
    private String brandNameCn;
    /**
     * 品牌英文名称
     */
    @NotBlank(message = "{NotBlank.SysBrandVo.brandNameEn}")
    @ApiModelProperty("品牌英文名称")
    @Size(message = "{Size.SysBrandVo.brandNameEn}", max = 50)
    private String brandNameEn;
    /**
     * 注册日期
     */
    @ApiModelProperty("注册日期")
    @NotNull(message = "{NotNull.SysBrandVo.registerDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date registerDate;
    /**
     * 注册地址
     */
    @ApiModelProperty("注册地址")
    @Size(message = "{Size.SysBrandVo.registerAddress}", max = 100)
    private String registerAddress;
    /**
     * 复审周期值
     */
    @ApiModelProperty("复审周期值")
    @NotNull(message = "{NotNull.SysBrandVo.reviewCycleValue}")
    private Integer reviewCycleValue;
    /**
     * 注册编号
     */
    @ApiModelProperty("注册编号")
    private String registerCode;

    @ApiModelProperty("品牌logo")
    private Long logoId;

    @ApiModelProperty("所属公司")
    @Size(message = "{Size.SysBrandVo.companyNameCn}", max = 50)
    private String companyNameCn;

    @ApiModelProperty("公司英文名")
    @Size(message = "{Size.SysBrandVo.companyNameEn}", max = 50)
    private String companyNameEn;

    @ApiModelProperty("电话")
    @Size(message = "{Size.SysBrandVo.telephone}", max = 50)
    private String telephone;

    @ApiModelProperty("电子邮箱")
    @Size(message = "{Size.SysBrandVo.email}", max = 50)
    @Email
    private String email;

    @ApiModelProperty("品牌网址")
    @Size(message = "{Size.SysBrandVo.brandSite}", max = 50)
    private String brandSite;

    @ApiModelProperty("经营地址")
    @Size(message = "{Size.SysBrandVo.businessAddress}", max = 100)
    private String businessAddress;

    @ApiModelProperty("英文")
    @Size(message = "{Size.SysBrandVo.businessAddressEn}", max = 100)
    private String businessAddressEn;

    @ApiModelProperty("邮政编码")
    @Size(message = "{Size.SysBrandVo.postCode}", max = 50)
    private String postCode;
    /**
     * 品牌状态 0启用1禁用
     */
    @ApiModelProperty("品牌状态")
    private Integer isEnabled;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

}

