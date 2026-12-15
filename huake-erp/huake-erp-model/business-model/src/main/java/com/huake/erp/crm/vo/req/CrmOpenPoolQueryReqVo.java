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
 * 公海池搜索條件
 *
 * @author jiangzc
 * @since 2022-12-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmOpenPoolQueryReqVo", description = "公海池查询列表入参实体类")
public class CrmOpenPoolQueryReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5129116149277379717L;
    /**
     * 高级查询客户基础条件
     */
    @ApiModelProperty(value = "高级查询客户基础条件", hidden = true)
    List<CrmPageAdvancedConditionVo> advancedBase;

    @ApiModelProperty(value = "时间查询类型 1 创建时间 2 分管时间 3 联系时间 4 释放时间 5 收藏时间 6 删除时间 ")
    private Integer dateType;

    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("客户成交状态 未成交 0, 已成交 1")
    private List<Integer> dealStatusList;

    @ApiModelProperty("邮件关键字搜索")
    private String mailKeyword;

    @ApiModelProperty(value = "客户id集合")
    private List<Long> customerIds;

    @ApiModelProperty(value = "列表页漏斗分管人查询数据")
    private List<Long> chargeUserIds;
    /**
     * 跟进状态名称 3: 重点客户
     */
    @ApiModelProperty("跟进状态 3: 重点客户")
    private String traceStatus;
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
     * 创建时间排序
     */
    @ApiModelProperty("释放时间排序")
    private String releaseDataSort;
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
    /**
     * 客户来源集合漏斗
     */
    @ApiModelProperty(value = "客户来源集合", hidden = true)
    private List<String> customerSourceList;

    /**
     * 跟进状态漏斗
     */
    @ApiModelProperty(value = "跟进状态")
    private List<String> traceStatusList;

    /**
     * 客户等级漏斗
     */
    @ApiModelProperty(value = "客户等级")
    private List<Integer> customerLevelList;

    /**
     * 客户类型集合漏斗
     */
    @ApiModelProperty(value = "客户类型集合")
    private List<String> customerTypeList;

    /**
     * 业务类型集合漏斗
     */
    @ApiModelProperty(value = "业务类型")
    private List<String> businessTypeList;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;

    @ApiModelProperty("operateType 操作类型：1批量修改，2分配")
    private Integer operateType;

    @ApiModelProperty("语言版本")
    private String lang;

    /**
     * 是否忽略权限
     */
    private Boolean ignorePermission = false;

    /**
     * 高级搜索-联系时间筛选（时间范围 + 联系状态），contactStatus：0 全部 1 未联系 2 已联系（口径与私海客户高级搜索一致）
     */
    @ApiModelProperty("高级搜索-联系时间筛选（时间范围+联系状态，contactStatus 0全部 1未联系 2已联系）")
    private CustomerPeriodFilterVo contactTimeFilter;
}
