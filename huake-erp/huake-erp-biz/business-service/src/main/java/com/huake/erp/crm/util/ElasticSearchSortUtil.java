package com.huake.erp.crm.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.sort.ScriptSortBuilder;
import org.elasticsearch.search.sort.SortBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * es排序工具类
 *
 * @author heyangyang
 * @since 2025-12-03
 */
@Slf4j
public class ElasticSearchSortUtil {

    /**
     * 列表排序
     *
     * @param contactDataSort 联系时间排序
     * @param createDateSort  创建时间排序
     * @param updateDateSort  更新时间排序
     */
    public static List<SortBuilder<?>> sort(String contactDataSort, String createDateSort,
                                            String updateDateSort) {
        List<SortBuilder<?>> sortBuilders = new ArrayList<>();
        // 构建排序条件
        // 更新时间排序
        if (StrUtil.isNotBlank(contactDataSort)) {
            SortBuilder<?> sortContactDate = SortBuilders.fieldSort("contactTime").order(SortOrder.ASC);
            if (contactDataSort.equals("desc")) {
                sortContactDate = SortBuilders.fieldSort("contactTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortContactDate);
        }
        // 创建时间排序
        if (StrUtil.isNotBlank(createDateSort)) {
            SortBuilder<?> sortCreateDate = SortBuilders.fieldSort("createTime").order(SortOrder.ASC);
            if (createDateSort.equals("desc")) {
                sortCreateDate = SortBuilders.fieldSort("createTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortCreateDate);
        }
        // 更新时间排序
        if (StrUtil.isNotBlank(updateDateSort)) {
            SortBuilder<?> sortUpdateDate = SortBuilders.fieldSort("updateTime").order(SortOrder.ASC);
            if (updateDateSort.equals("desc")) {
                sortUpdateDate = SortBuilders.fieldSort("updateTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortUpdateDate);
        }
        // 默认排序
        sortBuilders.add(SortBuilders.fieldSort("contactTime").order(SortOrder.DESC));
        sortBuilders.add(SortBuilders.fieldSort("customerId").order(SortOrder.DESC));
        return sortBuilders;
    }


    /**
     * 列表排序
     *
     * @param sortField  排序字段
     * @param sortMethod 排序方式
     * @return {@link SortBuilder }<{@link ? }>
     */
    public static SortBuilder<?> sort(String sortField, String sortMethod) {
        // 构建排序条件
        SortBuilder<?> sortBuilder = SortBuilders.fieldSort(sortField).order(SortOrder.ASC);
        if (sortMethod.equals("desc")) {
            sortBuilder = SortBuilders.fieldSort(sortField).order(SortOrder.DESC);
        }
        return sortBuilder;
    }

    /**
     * 列表排序
     *
     * @param contactDataSort 联系时间排序
     * @param createDateSort  创建时间排序
     * @param updateDateSort  更新时间排序
     * @param releaseDateSort 释放时间排序
     */
    public static List<SortBuilder<?>> openSort(String contactDataSort, String createDateSort,
                                                String updateDateSort, String releaseDateSort) {
        List<SortBuilder<?>> sortBuilders = new ArrayList<>();
        // 构建排序条件
        // 更新时间排序
        if (StrUtil.isNotBlank(contactDataSort)) {
            SortBuilder<?> sortContactDate = SortBuilders.fieldSort("contactTime").order(SortOrder.ASC);
            if (contactDataSort.equals("desc")) {
                sortContactDate = SortBuilders.fieldSort("contactTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortContactDate);
        }
        // 创建时间排序
        if (StrUtil.isNotBlank(createDateSort)) {
            SortBuilder<?> sortCreateDate = SortBuilders.fieldSort("createTime").order(SortOrder.ASC);
            if (createDateSort.equals("desc")) {
                sortCreateDate = SortBuilders.fieldSort("createTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortCreateDate);
        }
        // 更新时间排序
        if (StrUtil.isNotBlank(updateDateSort)) {
            SortBuilder<?> sortUpdateDate = SortBuilders.fieldSort("updateTime").order(SortOrder.ASC);
            if (updateDateSort.equals("desc")) {
                sortUpdateDate = SortBuilders.fieldSort("updateTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortUpdateDate);
        }

        // 释放时间
        if (StrUtil.isNotBlank(releaseDateSort)) {
            SortBuilder<?> sortReleaseDate = SortBuilders.fieldSort("releaseTime").order(SortOrder.ASC);
            if (releaseDateSort.equals("desc")) {
                sortReleaseDate = SortBuilders.fieldSort("releaseTime").order(SortOrder.DESC);
            }
            sortBuilders.add(sortReleaseDate);
        }
        // 默认排序
        sortBuilders.add(SortBuilders.fieldSort("contactTime").order(SortOrder.DESC));
        sortBuilders.add(SortBuilders.fieldSort("customerId").order(SortOrder.DESC));
        return sortBuilders;
    }

    /**
     * 根据客户id排序调整
     *
     * @param customerIdListSort 客户id列表排序
     */
    public static List<SortBuilder<?>> customerIdAscSort(List<Long> customerIdListSort) {
        List<SortBuilder<?>> sortBuilders = new ArrayList<>();
        if (CollUtil.isEmpty(customerIdListSort)) {
            return sortBuilders;
        }

        // 排序调整
        Script orderScript = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                """
                         if (params.customerIds.contains(params._source.customerId)) {
                            return params.customerIds.indexOf(params._source.customerId);
                         } else {
                            return 99999;
                         }
                        """, Map.of("customerIds", customerIdListSort));

        ScriptSortBuilder scriptSortBuilder = new ScriptSortBuilder(orderScript, ScriptSortBuilder.ScriptSortType.NUMBER);
        sortBuilders.add(scriptSortBuilder);
        return sortBuilders;
    }

}
