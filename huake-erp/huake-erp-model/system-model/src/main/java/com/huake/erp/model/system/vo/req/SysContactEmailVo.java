package com.huake.erp.model.system.vo.req;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * 联系人邮箱查询
 *
 * @author heyangyang
 * @since 2023-08-02
 */
@Getter
@Setter
@ToString
public class SysContactEmailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3007913422294162445L;
    /**
     * 邮箱集合
     */
    private Set<String> emailList;

    /**
     * 联系人类型
     */
    private String moduleName;

    /**
     * 组织id
     */
    private Long orgId;

}
