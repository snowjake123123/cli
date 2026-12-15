package com.huake.erp.form.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 自定义表单使用统计响应
 *
 * @author 杨海生
 * @since 2026-04-14
 */
@Setter
@Getter
@ToString
public class SysCustomFormUsageStatRespVo {

    /**
     * 表单ID
     */
    private Long formId;

    /**
     * 使用次数
     */
    private Long useCount;

    /**
     * 最近使用时间
     */
    private Date lastUseTime;
}
