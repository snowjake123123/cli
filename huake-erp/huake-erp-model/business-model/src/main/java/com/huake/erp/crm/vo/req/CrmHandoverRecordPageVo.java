package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 交接分管人分页数据查询
 *
 * @author heyangyang
 * @since 2023-03-21
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmHandoverRecordPageVo", description = "交接分管人分页数据查询")
public class CrmHandoverRecordPageVo extends PageVO implements Serializable {
    /**
     * 查询的客户id信息
     */
    @ApiModelProperty("查询的客户id信息")
    private List<Long> customerIds;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;


    /**
     * 客户类型 0 我的客户  1 团队客户
     */
    @ApiModelProperty("客户类型 1 团队客户 不传值表明是全部客户")
    private Integer customerType;


}
