package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 制单人信息
 *
 * @author heyangyang
 * @since 2024-11-08
 */
@Getter
@Setter
public class OrderCreateUserVo implements Serializable {

    /**
     * 制单人编号
     */
    private String code;

    /**
     * 制单人姓名
     */
    private String createName;

    /**
     * 制单人id
     */
    private Long createId;

}
