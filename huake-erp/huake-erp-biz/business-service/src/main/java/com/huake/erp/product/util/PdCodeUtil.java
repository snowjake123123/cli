package com.huake.erp.product.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.model.base.constants.NumberConstants;

import java.util.List;
import java.util.Map;

/**
 * 产品编码提示拼接工具
 *
 * @since 2026-11-30
 */
public final class PdCodeUtil {

    private PdCodeUtil() {
    }

    /**
     * 拼接错误提示中的产品编码，最多展示三个，超出部分以 ... 结尾
     *
     * @param codeMap id与产品编码的映射
     * @param ids     需要展示的id列表
     * @return 逗号分隔的产品编码
     */
    public static String joinPdCodes(Map<Long, String> codeMap, List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return "";
        }
        List<String> codes = MapUtil.valuesOfKeys(codeMap, ids.iterator()).stream()
                .filter(ObjectUtil::isNotNull)
                .distinct()
                .toList();
        if (codes.size() > NumberConstants.THREE) {
            return CollUtil.join(CollUtil.sub(codes, 0, NumberConstants.THREE), StrPool.COMMA) + "...";
        }
        return CollUtil.join(codes, StrPool.COMMA);
    }
}
