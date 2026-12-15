package com.huake.erp.business.util;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.beans.BeanUtils;

/**
 * 减少包裹内产品数量，保留直发与未改产品；尾箱单独分组，避免除法舍入丢件。
 *
 * @author 杨海生
 * @since 2026-11-12
 */
public final class SaleChangeParcelQuantityUtil {

    private SaleChangeParcelQuantityUtil() {
    }

    /**
     * 只返回发生减量的原包裹组及其新分组；目标是已打包件数上限，不增加包装。
     *
     * @param groups 完整包裹组及共包产品
     * @param targets 受影响产品的最终可发件数
     * @return 原包裹组ID及拆分后的各组；空列表表示本组产品已全部减为零
     */
    public static Map<Long, List<WmsPackingUpdateParcelGroup>> reduce(
            List<WmsPackingUpdateParcelGroup> groups, Map<Long, BigDecimal> targets) {
        Map<Long, BigDecimal> cuts = new HashMap<>();
        for (WmsPackingUpdateParcelGroup group : groups) {
            if (group.getParcelGroupCopyNum() == null || group.getParcelGroupCopyNum() <= 0) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            for (WmsProductParcelGroupRelation relation : group.getRelations()) {
                cuts.merge(relation.getPackingProductId(), relation.getPackingNum()
                        .multiply(BigDecimal.valueOf(group.getParcelGroupCopyNum())), BigDecimal::add);
            }
        }
        cuts.replaceAll((id, total) -> targets.containsKey(id) ? total.subtract(targets.get(id)).max(BigDecimal.ZERO) : BigDecimal.ZERO);
        Map<Long, List<WmsPackingUpdateParcelGroup>> result = new LinkedHashMap<>();
        for (WmsPackingUpdateParcelGroup group : groups.stream()
                .sorted(Comparator.comparing(WmsPackingUpdateParcelGroup::getParcelGroupId).reversed()).toList()) {
            if (Boolean.TRUE.equals(group.getIsFactoryDirect())) {
                continue;
            }
            Map<Long, BigDecimal> retained = new HashMap<>();
            boolean changed = false;
            for (WmsProductParcelGroupRelation relation : group.getRelations()) {
                Long id = relation.getPackingProductId();
                BigDecimal total = relation.getPackingNum().multiply(BigDecimal.valueOf(group.getParcelGroupCopyNum()));
                BigDecimal cut = cuts.getOrDefault(id, BigDecimal.ZERO).min(total);
                retained.put(id, total.subtract(cut));
                cuts.put(id, cuts.getOrDefault(id, BigDecimal.ZERO).subtract(cut));
                changed |= cut.signum() > 0;
            }
            if (changed) {
                result.put(group.getParcelGroupId(), split(group, retained));
            }
        }
        if (cuts.values().stream().anyMatch(value -> value.signum() > 0)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return result;
    }

    /**
     * 按各产品整箱和尾箱边界分段；不展开成逐件记录，也不均摊改变共包的未改产品。
     */
    private static List<WmsPackingUpdateParcelGroup> split(WmsPackingUpdateParcelGroup group, Map<Long, BigDecimal> retained) {
        TreeSet<Integer> boundaries = new TreeSet<>(List.of(0, group.getParcelGroupCopyNum()));
        for (WmsProductParcelGroupRelation row : group.getRelations()) {
            if (row.getPackingNum().signum() > 0) {
                BigDecimal[] division = retained.get(row.getPackingProductId()).divideAndRemainder(row.getPackingNum());
                int full = division[0].intValueExact();
                boundaries.add(full);
                if (division[1].signum() > 0) {
                    boundaries.add(full + 1);
                }
            }
        }
        List<Integer> offsets = new ArrayList<>(boundaries);
        List<WmsPackingUpdateParcelGroup> result = new ArrayList<>();
        for (int i = 0; i < offsets.size() - 1; i++) {
            int offset = offsets.get(i);
            List<WmsProductParcelGroupRelation> relations = new ArrayList<>();
            for (WmsProductParcelGroupRelation old : group.getRelations()) {
                BigDecimal remaining = retained.get(old.getPackingProductId())
                        .subtract(old.getPackingNum().multiply(BigDecimal.valueOf(offset)));
                BigDecimal quantity = remaining.max(BigDecimal.ZERO).min(old.getPackingNum());
                if (quantity.signum() > 0) {
                    WmsProductParcelGroupRelation row = new WmsProductParcelGroupRelation();
                    BeanUtils.copyProperties(old, row);
                    row.setPackingNum(quantity);
                    relations.add(row);
                }
            }
            if (!relations.isEmpty()) {
                WmsPackingUpdateParcelGroup part = new WmsPackingUpdateParcelGroup();
                BeanUtils.copyProperties(group, part);
                part.setParcelGroupCopyNum(offsets.get(i + 1) - offset);
                part.setRelations(relations);
                // shortcut: 无法根据产品减少件数计算包裹尺寸和实测重量，暂时保留原值；重新称重后在原包装页面修改。
                result.add(part);
            }
        }
        return result;
    }
}
