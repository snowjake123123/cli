package com.huake.erp.crm.vo.req;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.google.common.collect.Lists;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 客户冲突查询条件
 *
 * @author heyangyang
 * @since 2023-01-06
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerConflictReqVo", description = "客户冲突查询")
public class CrmCustomerConflictReqVo extends PageVO {


    @Serial
    private static final long serialVersionUID = -3497078355035926215L;

    /**
     * 搜索字段（下拉选项，与 CustomerConflictFieldEnum 一致）
     * 为空时走原有模糊搜索
     */
    @ApiModelProperty("搜索字段")
    private String searchField;
    /**
     * 精确匹配开关
     * true: 使用 = 精确匹配，false: 使用 LIKE 模糊匹配
     * 仅在 searchField 不为空时生效
     */
    @ApiModelProperty("精确匹配开关，true: 使用 = 精确匹配，false: 使用 LIKE 模糊匹配, 仅在searchField不为空时生效")
    private Boolean exactMatch;

    /**
     * 搜索条件(客户编码、客户名称、联系人、联系邮箱、手机、关注产品)
     */
    @ApiModelProperty("列表页搜索条件(客户编码、客户名称等他条件)")
    private String searchListKey;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称检索 移除所有空格(前后、中间)")
    private String customerNameRemoveSpace;

    /**
     * 搜索条件(客户编码、客户名称、联系人、联系邮箱、手机、关注产品)
     */
    @ApiModelProperty("合并搜索条件(客户编码、客户名称等他条件)")
    private String keyword;

    /**
     * 客户类型 0 我的客户  1 团队客户
     */
    @ApiModelProperty("客户类型 0 我的客户  1 团队客户 不传值表明是全部客户")
    private Integer customerType;

    /**
     * 客户状态：0:私海，1:公海，2:静默客户，3:黑名单, -1:回收站
     */
    @ApiModelProperty(value = "客户所在位置0:私海，1:公海，2:静默客户，3:黑名单, -1:回收站")
    private List<Integer> customerStatuses;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty(value = "回收站类型：0 正常数据 1 回收站数据", hidden = true)
    private List<Integer> recycleTypes;

    /**
     * 客户主键集合
     */
    @ApiModelProperty(value = "客户主键集合")
    private List<Long> customerIds;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织Id", hidden = true)
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

    /**
     * 联系时间开始
     */
    @ApiModelProperty(value = "创建开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    /**
     * 联系时间结束
     */
    @ApiModelProperty(value = "创建结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    /**
     * 分管人集合
     */
    @ApiModelProperty(value = "分管人集合 0 我的客户  1 团队客户", hidden = true)
    private List<Long> userIds;

    /**
     * 部门id集合
     */
    @ApiModelProperty(value = "部门id集合")
    private List<Long> deptIds;

    /**
     * 客户成交状态集合
     */
    @ApiModelProperty("客户成交状态 未成交 0, 已成交 1")
    private List<Integer> dealStatusList;

    /**
     * 客户来源集合 (目前存储的是名称)
     */
    @ApiModelProperty(value = "客户来源集合", hidden = true)
    private List<String> customerSourceList;

    /**
     * 跟进状态集合
     */
    @ApiModelProperty("跟进状态集合")
    private List<String> traceStatusList;

    /**
     * 客户等级集合
     */
    @ApiModelProperty(value = "客户等级集合")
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
     * 是否监管客户:0：非监管 1：监管
     */
    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    private Boolean hasSupervise;

    /**
     * 是否红旗客户：0：非红旗客户 1:红旗客户
     */
    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    private Boolean hasRed;

    @ApiModelProperty(value = "客户排序id集合(whatsapp查看客户的时候使用)", hidden = true)
    private List<Long> customerIdListSort;

    @ApiModelProperty("语言版本")
    private String lang;

    @ApiModelProperty("是否包含回收站")
    private Boolean containRecycle = false;

    /**
     * 高级搜索
     */
//    @ApiModelProperty("高级搜索")
//    private CrmCustomerConflictAdvancedReqVo advanced;
    public String getSearchListKey() {
        return CharSequenceUtil.trim(searchListKey);
    }

    /**
     * 兼容null部门数据的做法
     *
     * @return 全部客户 id
     */
    public List<Long> getUserIds() {
        List<Long> allUserIds = Lists.newArrayList();
        if (CollUtil.isNotEmpty(deptIds) && deptIds.contains(NullDefaultConstants.NULL_LONG)) {
            allUserIds.add(NullDefaultConstants.NULL_LONG);
        }

        if (CollUtil.isNotEmpty(this.userIds)) {
            allUserIds.addAll(this.userIds);
        }
        return allUserIds;
    }


}
