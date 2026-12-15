package com.huake.erp.model.base.vo.agent;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Agent 写操作预览内容（业务 Service 构造，由 AgentWriteExecutor 签发确认令牌）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
public class AgentPreviewData {

    /** 将要写入的内容，保持插入顺序 */
    private Map<String, Object> willWrite = new LinkedHashMap<>();

    /** 提醒信息 */
    private List<String> warnings = new ArrayList<>();

    /** 未传、采用默认值的字段（用户可通过 --set 修改） */
    private List<AgentFieldDefaultVo> defaults = new ArrayList<>();

    /** 审计目标名称 */
    private String targetName;

    /**
     * 追加一项将写入的内容，空值忽略
     *
     * @param label 字段中文名
     * @param value 值
     * @return 当前对象
     */
    public AgentPreviewData put(String label, Object value) {
        if (value != null && !"".equals(value)) {
            willWrite.put(label, value);
        }
        return this;
    }

    /**
     * 追加一条提醒
     *
     * @param warning 提醒
     * @return 当前对象
     */
    public AgentPreviewData warn(String warning) {
        warnings.add(warning);
        return this;
    }
}
