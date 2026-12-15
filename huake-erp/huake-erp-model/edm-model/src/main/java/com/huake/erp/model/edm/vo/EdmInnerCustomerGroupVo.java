package com.huake.erp.model.edm.vo;

import com.huake.erp.crm.vo.req.EdmInnerAdvancedConditionVo;
import com.huake.erp.model.edm.entity.EdmCustomerGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 内部客群
 *
 * @author lwk
 * @date 2024/07/31
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "EdmCustomerGroupVo", description = "外部+内部客户")
public class EdmInnerCustomerGroupVo extends EdmCustomerGroup {

    @ApiModelProperty(value = "内部客群高级筛选条件")
    private List<EdmInnerAdvancedConditionVo> advancedConditionList;
    /**
     * 内部客户id集合
     */
    @ApiModelProperty(value = "内部客户id集合")
    private List<Long> innerCustomerIds;

    /**
     * 是否全选
     */
    @ApiModelProperty(value = "是否全选")
    private Boolean allChecked = Boolean.FALSE;


    /**
     * 常规搜索关键字
     */
    @ApiModelProperty(value = "常规搜索关键字")
    private String keyword;

    /**
     * 成交状态
     */
    @ApiModelProperty("成交状态 0 未成交 1 已成交")
    private List<String> dealStatusList;
}
