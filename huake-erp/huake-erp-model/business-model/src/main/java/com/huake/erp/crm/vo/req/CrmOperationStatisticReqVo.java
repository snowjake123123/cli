package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 客户运营统计表
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmOperationStatisticReqVo", description = "客户运营统计表")
public class CrmOperationStatisticReqVo extends StatisticCommonReqVo {

    @Serial
    private static final long serialVersionUID = -5386413028537816946L;

    /**
     * 用户id
     */
    @ApiModelProperty(value = "用户id")
    private Long userId;

    /**
     * 当前组织id
     */
    @ApiModelProperty(value = "当前租户id")
    private Long tenantId;

    /**
     * 用户id集合
     */
    @ApiModelProperty(value = "用户id集合")
    private String userIdStr;

    /**
     * 客户id集合
     */
    @ApiModelProperty(value = "客户id集合")
    private List<Long> customerIds;

    /**
     * 成交状态
     */
    @ApiModelProperty("成交状态 1 已成交")
    private String dealStatus;

}
