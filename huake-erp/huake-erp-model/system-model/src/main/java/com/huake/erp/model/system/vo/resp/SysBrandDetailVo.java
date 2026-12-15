package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 品牌信息表(SysBrandDetailVo)响应视图类
 *
 * @author kimi
 * @since 2022-11-18
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBrandDetailVo", description = "SysBrandDetailVo对象")
public class SysBrandDetailVo extends BaseVo {
    /**
     * 品牌id
     */
    @ApiModelProperty("品牌的id")
    private Long brandId;
    /**
     * 品牌编码
     */
    @ApiModelProperty("品牌编码")
    private String brandCode;
    /**
     * 所属组织机构名称
     */
    @ApiModelProperty("所属组织机构名称")
    private String orgName;
    /**
     * 所属组织机构id
     */
    @ApiModelProperty("所属组织机构id")
    private Long orgId;

    /**
     * 品牌中文名称
     */
    @ApiModelProperty("品牌中文名称")
    private String brandNameCn;
    /**
     * 品牌英文名称
     */
    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;
    /**
     * 注册日期
     */
    @ApiModelProperty("注册日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date registerDate;
    /**
     * 注册地址
     */
    @ApiModelProperty("注册地址")
    private String registerAddress;
    /**
     * 复审周期
     */
    @ApiModelProperty("复审周期")
    private String reviewCycle;
    /**
     * 复审周期值
     */
    @ApiModelProperty("复审周期值")
    private Integer reviewCycleValue;

    /**
     * 品牌状态 0启用1禁用
     */
    @ApiModelProperty("品牌状态")
    private Integer isEnabled;
    /**
     * 注册编号
     */
    @ApiModelProperty("注册编号")
    private String registerCode;

    @ApiModelProperty("品牌logoid")
    private Long logoId;

    @ApiModelProperty("品牌logo")
    private String logoPath;

    @ApiModelProperty("所属公司")
    private String companyNameCn;

    @ApiModelProperty("公司英文名")
    private String companyNameEn;

    @ApiModelProperty("电话")
    private String telephone;

    @ApiModelProperty("电子邮件")
    private String email;

    @ApiModelProperty("品牌网址")
    private String brandSite;

    @ApiModelProperty("经营地址")
    private String businessAddress;

    @ApiModelProperty("经营地址英文")
    private String businessAddressEn;

    @ApiModelProperty("邮政编码")
    private String postCode;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResp;
}

