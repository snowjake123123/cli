package com.huake.erp.model.system.vo.resp;

import cn.hutool.core.text.StrPool;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 联系人邮件信息
 *
 * @author heyangyang
 * @since 2025-02-28
 */
@Setter
@Getter
public class ContactMailRespVo implements Serializable {

    /**
     * 邮件id
     */
    private Long mailId;

    /**
     * 客户id
     */
    private Long customerId;

    /**
     * 联系人姓名
     */
    private String contactName;

    /**
     * 联系人id
     */
    private Long contactId;

    /**
     * 分组数据
     *
     * @return 唯一性分组数据
     */
    public String mailCustomerGroupName() {
        return mailId + StrPool.DASHED + customerId;
    }

}
