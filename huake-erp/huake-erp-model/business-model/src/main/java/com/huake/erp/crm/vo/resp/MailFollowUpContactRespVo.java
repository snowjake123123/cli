package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 联系人返回数据调整
 *
 * @author heyangyang
 * @since 2024-07-19
 */
@Getter
@Setter
@ToString
public class MailFollowUpContactRespVo {

    /**
     * 客户id
     */
    private Long customerId;

    /**
     * 常用邮箱
     */
    private String commonMail;

    /**
     * 备用邮箱
     */
    private String alternativeMail;

}
