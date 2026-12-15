package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 客户运营统计表(新开发)
 *
 * @author heyangyang
 * @since 2024-06-26
 */
@Getter
@Setter
public class CrmOperationStatisticNewReqVo extends StatisticCommonReqVo {

    /**
     * 限制建档/黑名单 邮箱
     */
    @ApiModelProperty(value = "限制建档/黑名单 邮箱", hidden = true)
    private List<String> restrictedMailList;

}
