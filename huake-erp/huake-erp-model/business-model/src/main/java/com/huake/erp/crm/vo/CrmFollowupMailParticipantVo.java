package com.huake.erp.crm.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 待跟进邮件往来人员的邮箱与姓名匹配结果。
 *
 * @author 杨海生
 * @since 2026-11-03
 */
@Getter
@Setter
public class CrmFollowupMailParticipantVo {

    /**
     * 标准小写邮箱地址。
     */
    private String address;

    /**
     * 当前客户联系人姓名或组织邮箱所属人员姓名。
     */
    private String name;
}
