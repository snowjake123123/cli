package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * chat服务请求接口
 *
 * @author heyangyang
 * @since 2025-12-02
 */

@Getter
@Setter
public class CrmChatPageReqVo extends StatisticCommonReqVo implements Serializable {

    @ApiModelProperty("聊天平台联系人唯一主键")
    private Long chatContactId;

    @ApiModelProperty(value = "客户所在位置0:私海，1:公海，2:静默客户，3:黑名单 (查询条件)")
    private List<Integer> customerStatuses;

    @ApiModelProperty(value = "客户排序id集合", hidden = true)
    private List<Long> customerIdSort;

    @ApiModelProperty(value = "公海按部门过滤", hidden = true)
    private List<Long> openPoolAuthDeptIds;

    @ApiModelProperty(value = "组织Id", hidden = true)
    private Long tenantId;

}
