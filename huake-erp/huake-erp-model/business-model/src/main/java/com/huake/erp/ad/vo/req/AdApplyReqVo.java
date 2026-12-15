package com.huake.erp.ad.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 广告申请查询请求VO
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel("广告申请查询参数")
public class AdApplyReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("投放渠道ID")
    private Long channelId;

    @ApiModelProperty("申请人姓名（模糊搜索）")
    private String applicantName;

    @ApiModelProperty("申请时间-开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("申请时间-结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("状态列表（多选）")
    private List<Integer> statusList;

    @ApiModelProperty("综合关键字（单据编号/计划名称/申请人，模糊搜索）")
    private String keyword;

    @ApiModelProperty("计划名称（模糊搜索）")
    private String planName;

    @ApiModelProperty("品牌名称（模糊搜索）")
    private String brandProduct;

    @ApiModelProperty("店铺账号（模糊搜索）")
    private String shopAccountId;

    @ApiModelProperty("申请部门ID")
    private Long deptId;

    @ApiModelProperty("申请部门名称（模糊搜索）")
    private String deptName;

    @ApiModelProperty("服务商（模糊搜索）")
    private String serviceProvider;

    @ApiModelProperty("品牌名称列表（静态漏斗多选）")
    private List<String> brandList;

    @ApiModelProperty("渠道ID列表（静态漏斗多选，仅预置渠道有值）")
    private List<Long> channelIdList;

    @ApiModelProperty("渠道名称列表（动态漏斗多选，投放渠道取自客户来源辅助资料时按名称筛选）")
    private List<String> channelNameList;

    @ApiModelProperty("店铺账号列表（静态漏斗多选）")
    private List<String> shopList;

    @ApiModelProperty("申请人姓名列表（动态漏斗多选）")
    private List<String> applicantNameList;

    @ApiModelProperty("部门名称列表（动态漏斗多选）")
    private List<String> deptNameList;

    @ApiModelProperty("服务商列表（动态漏斗多选）")
    private List<String> serviceProviderList;

    @ApiModelProperty("币别列表（静态漏斗多选：CNY/USD/EUR/HKD）")
    private List<String> currencyList;
}
