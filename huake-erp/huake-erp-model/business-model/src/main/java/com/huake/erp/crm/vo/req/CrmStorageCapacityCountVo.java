package com.huake.erp.crm.vo.req;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 用户查询
 *
 * @author heyangyang
 * @since 2023-10-30
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CrmStorageCapacityCountVo implements Serializable {

    /**
     * 组织id
     */
    private Long orgId;

    /**
     * 用户id集合
     */
    private List<Long> userIdList;

    /**
     * 客户状态
     */
    private String dealStatus;

    /**
     * 移除客户信息
     */
    private List<Long> noCustomerIdList;
}
