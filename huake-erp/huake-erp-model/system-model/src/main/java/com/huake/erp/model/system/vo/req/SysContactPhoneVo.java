package com.huake.erp.model.system.vo.req;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 联系人电话查询
 *
 * @author kimi
 * @since 2025-12-10
 **/
@Getter
@Setter
@ToString
public class SysContactPhoneVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3007913422294162445L;
    /**
     * 联系电话
     */
    private String phone;
    /**
     * 座机
     */
    private String landlinePhone;
    /**
     * 工作电话
     */
    private String workPhone;

    /**
     * 联系人名称
     */
    private String contactName;
    /**
     * 联系人id
     */
    private Long contactId;

}
