package com.huake.erp.user.util;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.user.vo.req.CommonDataVo;

import java.util.List;

/**
 * 排序服务类
 *
 * @author heyangyang
 * @since 2023-10-07
 */
public class CommonSortUtil {

    /**
     * 获取分类深度
     *
     * @param sortList    排序数据
     * @param categoryIds 類目id集合
     */
    public static int getCategoryIds(List<CommonDataVo> sortList, List<Long> categoryIds, int depth) {
        if (CollUtil.isEmpty(sortList)) {
            return depth;
        }

        int sameLayer = 0;
        for (CommonDataVo commonDataVo : sortList) {
            categoryIds.add(commonDataVo.getId());
            int resultTmp = getCategoryIds(commonDataVo.getChildList(), categoryIds, depth + 1);
            sameLayer = Math.max(resultTmp, sameLayer);
        }
        return sameLayer;
    }

}
