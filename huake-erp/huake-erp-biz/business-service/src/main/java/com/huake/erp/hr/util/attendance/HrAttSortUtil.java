package com.huake.erp.hr.util.attendance;

import com.huake.erp.model.base.vo.SortVO;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 考勤列表排序白名单工具类：Service 层先按合法排序字段过滤，避免非法 sortKey 进入 Mapper。
 *
 * @author sunxk
 * @since 2026-11-27
 */
public final class HrAttSortUtil {
    private HrAttSortUtil() {
    }

    /**
     * 按白名单过滤排序参数，保留前端传入的顺序；排序方向的合法性由 SortVO#setSortValue 统一收口。
     *
     * @param sorts 前端传入的排序参数，可为空
     * @param allowedKeys 该列表允许排序的字段名，需与 Mapper XML 的排序分支保持一致
     * @return 过滤后的排序参数；全部不合法时为空列表，由 Mapper XML 回落默认排序
     */
    public static List<SortVO> filterSorts(List<SortVO> sorts, Set<String> allowedKeys) {
        if (sorts == null || sorts.isEmpty()) {
            return sorts;
        }
        // 只放行白名单内的 sortKey，空元素与非法字段直接丢弃
        return sorts.stream()
                .filter(Objects::nonNull)
                .filter(sort -> sort.getSortKey() != null && allowedKeys.contains(sort.getSortKey()))
                .toList();
    }
}
