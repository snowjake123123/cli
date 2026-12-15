package com.huake.erp.crm.vo.req;

/**
 * 客户根基记录邮件查询
 *
 * @author heyangyang
 * @since 2023-04-13
 */

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * 跟进记录邮件
 *
 * @author heyangyang
 * @since 2023-04-13
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowUpRecordMailVo", description = "CrmFollowUpRecordMailVo")
public class CrmFollowUpRecordMailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1738830299972141299L;

    /**
     * 联系人邮箱
     */
    @ApiModelProperty("联系人邮箱")
    private Set<String> customerEmails;

    /**
     * 客户分管人邮箱账号集合
     */
    @ApiModelProperty("客户分管人邮箱账号集合")
    private Set<Long> personChargeEmailAccountIds;

}
