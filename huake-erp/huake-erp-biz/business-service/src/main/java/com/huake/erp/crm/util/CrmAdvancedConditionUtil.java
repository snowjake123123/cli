package com.huake.erp.crm.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.crm.vo.req.CrmPageAdvancedConditionVo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 客户高级筛选条件处理工具
 *
 * @author 杨海生
 * @since 2026-07-23
 */
public final class CrmAdvancedConditionUtil {

    /**
     * 城市高级筛选字段标识
     */
    private static final Integer CITY_KEY = 10;

    /**
     * 关注行业高级筛选字段标识
     */
    private static final Integer INDUSTRY_KEY = 13;

    /**
     * 工具类禁止实例化
     */
    private CrmAdvancedConditionUtil() {
    }

    /**
     * 标准化城市、关注行业的多关键词查询值
     *
     * @param advancedList 高级筛选条件
     */
    public static void normalizeKeywordValues(List<CrmPageAdvancedConditionVo> advancedList) {
        if (CollUtil.isEmpty(advancedList)) {
            return;
        }
        advancedList.stream()
                .filter(CrmAdvancedConditionUtil::isKeywordCondition)
                .forEach(CrmAdvancedConditionUtil::normalizeKeywordValue);
    }

    /**
     * 判断是否为支持逗号分隔的关键词条件
     *
     * @param condition 高级筛选条件
     * @return 是否为关键词条件
     */
    private static boolean isKeywordCondition(CrmPageAdvancedConditionVo condition) {
        return condition != null
                && (CITY_KEY.equals(condition.getKey()) || INDUSTRY_KEY.equals(condition.getKey()));
    }

    /**
     * 将数组和逗号分隔的关键词统一转换为去重后的关键词集合
     *
     * @param condition 高级筛选条件
     */
    private static void normalizeKeywordValue(CrmPageAdvancedConditionVo condition) {
        List<Object> values = condition.getValue();
        if (CollUtil.isEmpty(values)) {
            return;
        }
        Set<String> keywords = new LinkedHashSet<>();
        for (Object value : values) {
            if (value == null) {
                continue;
            }
            String[] splitValues = value.toString().split("[,，]");
            for (String splitValue : splitValues) {
                String keyword = StrUtil.trim(splitValue);
                if (StrUtil.isNotBlank(keyword)) {
                    keywords.add(keyword);
                }
            }
        }
        condition.setValue(new ArrayList<>(keywords));
    }
}
