package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 邮件跟进信息
 *
 * @author heyangyang
 * @since 2024-07-19
 */
@Getter
@Setter
@ToString
public class MailFollowUpRespVo implements Serializable {

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 邮件id
     */
    private Long mailId;

    /**
     * 客户id
     */
    private Long customerId;

    /**
     * 跟进客户
     */
    private List<Long> customerIds;

}
