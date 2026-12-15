package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 客户分类统计信息
 *
 * @author heyangyang
 * @since 2024-06-21
 */
@Getter
@Setter
public class CrmTypeStatisticRespVo {

    /**
     * 跟进状态名称
     */
    @ApiModelProperty(value = "跟进状态名称")
    private List<CustomerStatisticBaseRespVo> traceStatusNamelList;

    /**
     * 客户等级
     */
    @ApiModelProperty(value = "客户等级")
    private List<CustomerStatisticBaseRespVo> customerLevelList;

    /**
     * 客户类型
     */
    @ApiModelProperty(value = "客户类型")
    private List<CustomerStatisticBaseRespVo> customerTypeNameList;

    /**
     * 业务类型名称
     */
    @ApiModelProperty(value = "业务类型名称")
    private List<CustomerStatisticBaseRespVo> businessTypeNameList;

}
