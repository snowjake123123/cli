package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 邮件营销内部客户分页返回对象
 *
 * @author lwk
 * @date 2024/07/04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmInnerCustomerAdvancePageVo", description = "邮件营销内部客户高级查询分页返回对象")
public class EdmInnerCustomerAdvancePageVo extends PageVO {
    /**
     * 客群ID
     */
    @ApiModelProperty(value = "客群ID")
    private Long groupId;
    /**
     * 成交状态
     */
    @ApiModelProperty("成交状态 0 未成交 1 已成交")
    private List<String> dealStatusList;
    /**
     * 当前操作人用户id
     */
    @ApiModelProperty(value = "当前操作人用户id", hidden = true)
    private Long currentUserId;
    /**
     * 私海分管人id集合
     */
    @ApiModelProperty(value = "分管人id集合")
    private List<Long> chargeUserIds;

    /**
     * 权限范围内(是否公海可见)分管人集合,公海专用
     */
    @ApiModelProperty(value = "权限范围内(是否公海可见)分管人集合", hidden = true)
    private List<Long> deptIds;
    /**
     * 联系时间排序
     */
    @ApiModelProperty(value = "联系时间排序")
    private String contactDataSort;

    /**
     * 高级查询条件
     */
    @ApiModelProperty(value = "advancedConditionList")
    private List<EdmInnerAdvancedConditionVo> advancedList;
    /**
     * 高级查询客户基础条件
     */
    @ApiModelProperty(value = "高级查询客户基础条件", hidden = true)
    private List<EdmInnerAdvancedConditionVo> advancedBase;

    /**
     * 高级查询分管人条件
     */
    @ApiModelProperty(value = "高级查询关注分管人条件", hidden = true)
    private EdmInnerAdvancedConditionVo advancedChargeUser;
    /**
     * 高级查询关注行业条件
     */
    @ApiModelProperty(value = "高级查询关注行业条件", hidden = true)
    private EdmInnerAdvancedConditionVo advancedIndustry;
    /**
     * 高级查询客户详情条件
     */
    @ApiModelProperty(value = "高级查询客户详情条件", hidden = true)
    private List<EdmInnerAdvancedConditionVo> advancedDetail;

    /**
     * 高级查询客户联系人条件
     */
    @ApiModelProperty(value = "高级查询客户联系人条件", hidden = true)
    private EdmInnerAdvancedConditionVo advancedContact;
    /**
     * 屏蔽客户关键字
     */
    @ApiModelProperty("屏蔽客户关键字")
    private String banKeyword;

    /**
     * 客户ID
     */
    @ApiModelProperty(value = "客户ID")
    List<Long> customerIds;

    /**
     * 已在内部客群的客户Id
     */
    @ApiModelProperty(value = "已在内部客群的客户Id", hidden = true)
    List<Long> innerCustomerIds;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

}