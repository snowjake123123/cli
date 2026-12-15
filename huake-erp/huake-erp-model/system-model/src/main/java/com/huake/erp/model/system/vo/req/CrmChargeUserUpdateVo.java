package com.huake.erp.model.system.vo.req;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 客户分管人数据更新
 *
 * @author heyangyang
 * @since 2024-05-17
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CrmChargeUserUpdateVo implements Serializable {

    /**
     * 组织id
     */
    private Long orgId;


    /**
     * 用户id
     */
    private Long userId;


    /**
     * 客户id
     */
    private List<Long> customerIdList;

}
