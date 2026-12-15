package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 客户分类统计
 *
 * @author kimi
 * @since 2023-12-15
 **/
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmTypeStatisticReqVo", description = "客户分类统计")
public class CrmTypeStatisticReqVo extends StatisticCommonReqVo {

    @Serial
    private static final long serialVersionUID = -5386413028537816946L;

    @ApiModelProperty("客户类型 0全部1私海2公海")
    private Integer crmType;

}
