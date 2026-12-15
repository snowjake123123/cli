package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 客户列表返回数据
 *
 * @author heyangyang
 * @since 2022-12-02
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerListVo", description = "CrmCustomerListVo对象")
public class CrmCustomerListVo extends CrmCustomerBase {

    @Serial
    private static final long serialVersionUID = -1509997606280244614L;

    /**
     * 分管人用户集合
     */
    @ApiModelProperty("分管人用户集合")
    private List<CrmChargeUserVo> chargeUsers;

    /**
     * 成交状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态名称")
    private String dealStatusName;

    /**
     * 跟进状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    /**
     * 客户类型名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型名称")
    private String customerTypeName;

    /**
     * 跟进期限（天）
     */
    @ApiModelProperty("跟进期限（天） 跟进期限+未联系天数=客户释放公海天数(距离释放日期还有多少天)")
    private Long followUpPeriod;

    /**
     * 释放日期
     */
    @ApiModelProperty("释放日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date releaseDate;

    /**
     * 待跟进原因
     */
    @ApiModelProperty("待跟进原因")
    private String followedUpReason;

    @ApiModelProperty("待跟进原因i18n")
    private I18nParam followedUpReasonI18n;

    /**
     * 客户商机待跟进原因轻量摘要，仅在待跟进或五类原因筛选时返回。
     */
    @ApiModelProperty("客户商机待跟进原因摘要")
    private CrmFollowupSummaryRespVo followupSummary;

    /**
     * 未联系天数
     */
    @ApiModelProperty("未联系天数 目前无数据")
    private Long daysNotContacted;

    /**
     * 组织名称
     */
    @ApiModelProperty("组织名称")
    private String orgName;

    /**
     * 国家名称
     */
    @ApiModelProperty("国家名称")
    private Integer countryId;

    /**
     * 国家名称
     */
    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("国家英文名称")
    private String countryNameEn;

    /**
     * 备注信息
     */
    @ApiModelProperty("备注信息")
    private String remarks;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ApiModelProperty("关注产品(此处非具体产品) 多个逗号分隔")
    private String focusProduct;

    /**
     * 部门信息
     */
    @ApiModelProperty("部门信息")
    private List<SysDept> deptList;
    private List<Long> deptIds;

    /**
     * 所在位置
     */
    @ApiModelProperty("所在位置")
    private String position;

    @ApiModelProperty("是否被选中")
    private Boolean checked;

    @ApiModelProperty("客户标签集合")
    private List<CrmCustomerTag> customerTags;

    /**
     * 客户收藏信息
     */
    @ApiModelProperty("收藏时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date favouriteTime;

    @ApiModelProperty("收藏人id")
    private Long favouriteUserId;

    @ApiModelProperty("收藏人姓名")
    private String favouriteUserName;

    @ApiModelProperty("收藏数量")
    private Long favouriteCount;

    @ApiModelProperty("最小分管日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date minChargeDate;

    @ApiModelProperty("是否被收藏")
    private Boolean hasFavourite = false;

    /**
     * 被删除原因
     */
    @ApiModelProperty("被删除原因")
    private String delReason;

    /**
     * 合并删除时保留的客户id
     */
    @ApiModelProperty("合并删除时保留的客户id")
    private Long retainCustomerId;

    /**
     * 合并删除时保留的客户Code
     */
    @ApiModelProperty("合并删除时保留的客户Code")
    private String retainCustomerName;
}
