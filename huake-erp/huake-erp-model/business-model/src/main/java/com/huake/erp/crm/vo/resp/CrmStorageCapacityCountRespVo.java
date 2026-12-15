package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 查询用户库容的数据
 *
 * @author heyangyang
 * @since 2023-10-30
 */
@Setter
@Getter
public class CrmStorageCapacityCountRespVo implements Serializable {

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 用户库容
     */
    private Integer count;

}
