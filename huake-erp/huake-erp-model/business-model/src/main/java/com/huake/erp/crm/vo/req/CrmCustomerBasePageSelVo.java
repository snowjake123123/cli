package com.huake.erp.crm.vo.req;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 客户分页查询条件
 *
 * @author heyangyang
 * @since 2022-12-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerBasePageSelVo", description = "CrmCustomerBasePageSelVo对象")
public class CrmCustomerBasePageSelVo extends StatisticCommonReqVo {

    @Serial
    private static final long serialVersionUID = 5519443421510598331L;
    /**
     * 高级查询客户基础条件
     */
    @ApiModelProperty(value = "高级查询客户基础条件", hidden = true)
    List<CrmPageAdvancedConditionVo> advancedBase;
    /**
     * 查询范围 1 我的 2 团队
     */
    @ApiModelProperty(value = "查询范围 1 我的 2 全部")
    private Integer type;

    @ApiModelProperty(value = "时间查询类型 1 创建时间 2 分管时间 3 联系时间 4 释放时间 5 收藏时间 6 删除时间 ")
    private Integer dateType;

    /**
     * 高级搜索-联系时间筛选（时间范围 + 联系状态），contactStatus：0 全部 1 未联系 2 已联系
     * 私海/监管/收藏列表及其漏斗共用（挂于父类，setPageParam 统一换算 rangeType 为起止日期）
     */
    @ApiModelProperty("高级搜索-联系时间筛选（时间范围+联系状态，contactStatus 0全部 1未联系 2已联系）")
    private CustomerPeriodFilterVo contactTimeFilter;

    /**
     * 高级搜索-日程日期筛选，筛选时间段内有日程安排的客户（日程日期取日程安排的时间，私海专属）
     */
    @ApiModelProperty("高级搜索-日程日期筛选（时间段内有日程安排）")
    private CustomerPeriodFilterVo scheduleDateFilter;

    /**
     * 高级搜索-指导建议筛选，筛选时间段内填写过指导建议的客户（取指导建议创建日期，私海专属）
     */
    @ApiModelProperty("高级搜索-指导建议筛选（时间段内填写过指导建议）")
    private CustomerPeriodFilterVo guidanceFilter;

    /**
     * 搜索条件(客户编码、客户名称、联系人、联系邮箱、手机、关注产品)
     */
    @ApiModelProperty("搜索条件(客户编码、客户名称、客户简称、国家、联系人、电话（固定座机、联系电话、工作电话）、" +
            "邮箱(联系邮箱、备用邮箱)、whatsapp、微信、关注产品、关注行业)")
    private String searchKey;
    /**
     * 邮件关键字搜索
     */
    @ApiModelProperty("邮件关键字搜索")
    private String mailKeyword;
    /**
     * 跟进状态名称 3: 重点客户
     */
    @ApiModelProperty("跟进状态")
    private String traceStatusName;
    /**
     * 客户状态：0:常规状态1:公海池2:客户池3:黑名单
     */
    @ApiModelProperty(value = "客户状态：0:常规状态1:公海池2:客户池3:黑名单", hidden = true)
    private Integer customerStatus;

    @ApiModelProperty(value = "是否待跟进 1 是 0 false")
    private Boolean followedUp;
    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织Id", hidden = true)
    private Long tenantId;
    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty(value = "回收站类型：0 正常数据 1 回收站数据", hidden = true)
    private Integer recycleType;
    /**
     * 客户来源集合
     */
    @ApiModelProperty(value = "客户来源集合", hidden = true)
    private List<String> customerSourceList;
    /**
     * 成交状态
     */
    @ApiModelProperty("成交状态 0 未成交 1 已成交")
    private List<String> dealStatusList;
    /**
     * 跟进状态
     */
    @ApiModelProperty(value = "跟进状态")
    private List<String> traceStatusList = new ArrayList<>();

    /**
     * 跟进状态（单值，兼容旧版MyBatis XML中的 record.traceStatus 条件）
     */
    @ApiModelProperty(value = "跟进状态（单值）", hidden = true)
    private String traceStatus;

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
    @ApiModelProperty(value = "业务类型")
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
     * 跟单员漏斗
     */
    @ApiModelProperty(value = "跟单员漏斗")
    private List<Long> followerIdList;
    /**
     * 客户id集合
     */
    @ApiModelProperty(value = "客户id集合")
    private List<Long> customerIds;
    /**
     * 分管人id集合
     */
    @ApiModelProperty(value = "分管人id集合")
    private List<Long> chargeUserIds = new ArrayList<>();
    /**
     * 当前操作人用户id
     */
    @ApiModelProperty(value = "当前操作人用户id")
    private Long currentUserId;

    @ApiModelProperty(value = "是否释放公海")
    private Boolean releaseHighSea;

    @ApiModelProperty(value = "释放时间")
    private Date releaseDate;
    /**
     * 高级查询分管人条件
     */
    @ApiModelProperty(value = "高级查询关注分管人条件", hidden = true)
    private CrmPageAdvancedConditionVo advancedChargeUser;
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

    @ApiModelProperty(value = "待跟进原因漏斗")
    private List<Integer> followedUpTypeList;
    /**
     * 联系时间开始
     */
    @ApiModelProperty(value = "联系时间开始")
    private Date contactTimeStart;

    /**
     * 联系时间结束
     */
    @ApiModelProperty(value = "联系时间结束")
    private Date contactTimeEnd;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    private Boolean hasSupervise;

    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    private Boolean hasRed;

    /**
     * 查询范围 1 全部客户 2 待跟进客户 3 未成交客户 4 成交客户 5 重点客户
     */
    @ApiModelProperty(value = "查询范围 1 全部客户 2 客户商机 3 新增客户 4 监管客户 5 重点客户 6 公海客户 7 静默客户 8 黑名单")
    private Integer range;

    @ApiModelProperty("公海按部门过滤")
    private List<Long> openPoolAuthDeptIds;

    @ApiModelProperty(value = "新客户展示时间范围")
    private Date newCustomerDate;

    @ApiModelProperty("客户身份:0：新客户 1：老客户")
    private Integer customerIdentity;

    @ApiModelProperty("语言版本")
    private String lang;

    /**
     * 合并私海与公海查询时跳过监管客户限定条件。
     */
    @ApiModelProperty(value = "是否跳过监管客户限定条件", hidden = true)
    private Boolean excludeSuperviseFilter;

    public String getMailKeyword() {
        return CharSequenceUtil.trim(mailKeyword);
    }

    public String getSearchKey() {
        return CharSequenceUtil.trim(searchKey);
    }


    /**
     * 兼容null部门数据的做法
     *
     * @return 全部客户 id
     */
    public List<Long> getChargeUserIds() {
        List<Long> allUserIds = Lists.newArrayList();

        if (CollUtil.isNotEmpty(this.chargeUserIds)) {
            allUserIds.addAll(this.chargeUserIds);
        }
        return allUserIds;
    }
}
