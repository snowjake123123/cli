package com.huake.erp.crm.vo.req;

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
 * 黑名单入参
 *
 * @author jiangzc
 * @since 2022-12-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmBlacklistQueryReqVo", description = "黑名单查询列表入参实体类")
public class CrmBlacklistQueryReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5129116149277379717L;
    /**
     * 高级查询客户基础条件
     */
    @ApiModelProperty(value = "高级查询客户基础条件", hidden = true)
    List<CrmPageAdvancedConditionVo> advancedBase;

    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("客户成交状态 未成交 0, 已成交 1")
    private Integer dealStatus;

    @ApiModelProperty(value = "客户id集合")
    private List<Long> customerIds;

    @ApiModelProperty("高级搜索条件设置")
    private CrmBlacklistPageAdvancedVo advanced;

    @ApiModelProperty("客户成交状态 未成交 0, 已成交 1")
    private List<Integer> dealStatusList;

    /**
     * 客户来源集合
     */
    @ApiModelProperty(value = "客户来源集合", hidden = true)
    private List<String> customerSourceList;
    /**
     * 跟进状态集合
     */
    @ApiModelProperty("跟进状态集合")
    private List<String> traceStatusList;
    /**
     * 客户等级
     */
    @ApiModelProperty(value = "客户等级")
    private List<Integer> customerLevelList;
    /**
     * 客户类型集合
     */
    @ApiModelProperty(value = "客户类型集合")
    private List<String> customerTypeList;
    /**
     * 业务类型集合
     */
    @ApiModelProperty(value = "业务类型集合")
    private List<String> businessTypeList;
    /**
     * 星级标签集合
     */
    @ApiModelProperty(value = "星级标签")
    private List<String> starLevelList;

    /**
     * 客户标签集合
     */
    @ApiModelProperty(value = "客户标签")
    private List<String> customerTagList;
    /**
     * 部门id集合
     */
    @ApiModelProperty(value = "部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    private Boolean hasSupervise;

    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    private Boolean hasRed;
    /**
     * 联系时间排序
     */
    @ApiModelProperty(value = "联系时间排序")
    private String contactDataSort;
    /**
     * 创建时间排序
     */
    @ApiModelProperty("创建时间排序")
    private String createDateSort;
    /**
     * 高级查询关注行业条件
     */
    @ApiModelProperty(value = "高级查询关注行业条件", hidden = true)
    private CrmPageAdvancedConditionVo advancedIndustry;
    /**
     * 高级查询客户详情条件
     */
    @ApiModelProperty(value = "高级查询客户详情条件", hidden = true)
    private List<CrmPageAdvancedConditionVo> advancedDetail;
    /**
     * 高级搜索条件
     */
    @ApiModelProperty(value = "高级搜索条件")
    private List<CrmPageAdvancedConditionVo> advancedList;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

    @ApiModelProperty("语言版本")
    private String lang;

    /**
     * 高级搜索-联系时间筛选（时间范围 + 联系状态），contactStatus：0 全部 1 未联系 2 已联系（口径与私海客户高级搜索一致）
     */
    @ApiModelProperty("高级搜索-联系时间筛选（时间范围+联系状态，contactStatus 0全部 1未联系 2已联系）")
    private CustomerPeriodFilterVo contactTimeFilter;
}
