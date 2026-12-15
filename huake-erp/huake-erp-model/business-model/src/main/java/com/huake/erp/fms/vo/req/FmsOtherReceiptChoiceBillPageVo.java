package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 其他付款单查询条件
 *
 * @author jiangzc
 * @since 2025-12-29
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsOtherReceiptChoiceBillPageVo", description = "其他付款单 关联单据查询条件")
public class FmsOtherReceiptChoiceBillPageVo extends PageVO {

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("当前登陆人")
    private Long currentUserId;

    @ApiModelProperty("当前查询的单据状态")
    private List<Integer> billStatusList;

}
