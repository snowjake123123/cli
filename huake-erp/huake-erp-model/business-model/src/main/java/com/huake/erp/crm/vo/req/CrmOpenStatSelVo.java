package com.huake.erp.crm.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 公海客户查询调整
 *
 * @author heyangyang
 * @since 2023-10-19
 */
@Getter
@Setter
public class CrmOpenStatSelVo implements Serializable {

    /**
     * 组织id
     */
    private Long orgId;

    /**
     * 客户状态集合
     */
    private List<Integer> customerStatusList;

}
