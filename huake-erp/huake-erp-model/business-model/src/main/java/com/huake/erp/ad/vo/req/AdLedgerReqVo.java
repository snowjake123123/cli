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
 * 广告台账查询请求VO（PRD 4.2.1：渠道/品牌视图切换 + 时间维度筛选）
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel("广告台账查询参数")
public class AdLedgerReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("视图类型：channel-按渠道展示（默认），brand-按品牌展示")
    private String viewType;

    @ApiModelProperty("渠道ID（按渠道视图时必选；投放渠道取自客户来源时可能为 null）")
    private Long channelId;

    @ApiModelProperty("渠道名称（按渠道视图选择卡片时必选，用于 channelId 为空时的兜底过滤）")
    private String channelName;

    @ApiModelProperty("店铺账号ID（按渠道视图选择卡片时必选，对应 marketing_ad_apply.shop_account_id，VARCHAR）")
    private String shopAccountId;

    @ApiModelProperty("品牌名称（按品牌视图时必选）")
    private String brandProduct;

    @ApiModelProperty("关联申请ID")
    private Long applyId;

    @ApiModelProperty("资源状态列表（多选：0-未开始，1-执行中，2-已完成）")
    private List<Integer> resourceStatusList;

    @ApiModelProperty("资源类型列表（多选）")
    private List<String> resourceTypeList;

    @ApiModelProperty("费用类型列表（多选：once/prepaid/free）")
    private List<String> costTypeList;

    @ApiModelProperty("申请人姓名（模糊搜索）")
    private String applicantName;

    @ApiModelProperty("品牌名称列表（多选，动态漏斗）")
    private List<String> brandProductList;

    @ApiModelProperty("渠道名称列表（多选，动态漏斗；投放渠道取自客户来源，以名称为准）")
    private List<String> channelNameList;

    @ApiModelProperty("申请人名称列表（多选，动态漏斗）")
    private List<String> applicantNameList;

    @ApiModelProperty("时间筛选维度：plan_start-计划开始日期，plan_end-计划结束日期，actual_start-实际开始日期，actual_end-实际结束日期")
    private String dateDimension;

    @ApiModelProperty("时间筛选-开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateBegin;

    @ApiModelProperty("时间筛选-结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateEnd;

    @ApiModelProperty("渠道类目/关键词/品牌（模糊搜索）")
    private String keyword;

    @ApiModelProperty("动态漏斗字段类型：brand-品牌名称，channel-渠道名称，applicant-申请人")
    private String fieldType;

    @ApiModelProperty("动态漏斗输入关键字（对目标字段模糊匹配）")
    private String funnelKeyword;
}
