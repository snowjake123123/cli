package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 系统资料数据获取
 *
 * @author heyangyang
 * @since 2025-02-27
 */
@Setter
@Getter
public class CrmSysDataRespVo implements Serializable {

    /**
     * 实际传入的值
     */
    private String value;

    /**
     * 显示的值
     */
    private String name;

}
