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

/**
 * 品牌信息表(SysBrand)响应视图类
 *
 * @author kimi
 * @since 2022-11-18
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBrandPageVo", description = "SysBrandPageVo对象")
public class SysBrandPageVo extends BaseVo {
    /**
     * 品牌id
     */
    @ApiModelProperty("品牌的id")
    private Long brandId;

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

    @ApiModelProperty("所属公司")
    private String companyNameCn;

    @ApiModelProperty("固定电话")
    private String telephone;

    @ApiModelProperty("电子邮箱")
    private String email;

    @ApiModelProperty("品牌网址")
    private String brandSite;

}

