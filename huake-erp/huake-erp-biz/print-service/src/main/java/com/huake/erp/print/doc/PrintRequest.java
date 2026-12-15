package com.huake.erp.print.doc;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * 取一张单据打印数据的请求
 *
 * @param id     单据 ID
 * @param fields 模板用到的字段路径；为 null 时取全部（设计器预览）。有英文版的字段中英文一起给，不按打印语言取
 * @param params 打印参数：用户打印前在业务页面里的选择（例如销售询价单勾选的报价），建打印会话时给 ql-print，取数时原样带回；没有时为 null。
 *               各单据自己定义格式并自己解析（不能信任：要按单据和数据权限重新校验）
 * @author kian
 * @since 2026-11-02
 */
public record PrintRequest(Long id, List<String> fields, JsonNode params) {

    /**
     * 模板是否用到某个前缀下的字段（fields 为 null 时视为全部用到），用来跳过不需要的部分
     *
     * @param prefix 路径前缀，例如 approvals、seals、order.lines.image
     * @return 用到时 true
     */
    public boolean uses(String prefix) {
        if (fields == null) {
            return true;
        }
        String dot = prefix + ".";
        return fields.stream().anyMatch(f -> f.equals(prefix) || f.startsWith(dot));
    }
}
