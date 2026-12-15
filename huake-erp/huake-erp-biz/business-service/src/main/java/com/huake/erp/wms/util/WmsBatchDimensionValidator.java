package com.huake.erp.wms.util;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 单据批次维度一致性校验（公用）。
 * <p>以 IS_ENABLED_BATCH_MANAGEMENT 参数为唯一正确口径：参数开启时单据明细必须全部含系统批次，
 * 参数关闭时明细必须全部不含批次；供盘点、调拨、退货等选批次单据提交时复用。</p>
 *
 * @author 杨海生
 * @since 2026-08-11
 */
public final class WmsBatchDimensionValidator {

    private WmsBatchDimensionValidator() {
    }

    /**
     * 校验明细行批次维度与当前批次参数是否一致。
     *
     * @param batchEnabled   当前批次参数值（IS_ENABLED_BATCH_MANAGEMENT）
     * @param systemBatchNos 明细行系统批次号集合，无批次的行可能为 null 或空字符串
     * @return 校验结果，区分口径不一致的两个方向
     */
    public static WmsBatchDimensionResult check(boolean batchEnabled, Collection<String> systemBatchNos) {
        if (batchEnabled) {
            // 参数开启：全部行必须含系统批次，存在无批次行则口径不一致
            return systemBatchNos.stream().allMatch(StrUtil::isNotBlank)
                    ? WmsBatchDimensionResult.PASS
                    : WmsBatchDimensionResult.BATCH_ENABLED_WITHOUT_BATCH_DATA;
        }
        // 参数关闭：全部行必须不含批次，存在批次行则口径不一致
        return systemBatchNos.stream().noneMatch(StrUtil::isNotBlank)
                ? WmsBatchDimensionResult.PASS
                : WmsBatchDimensionResult.BATCH_DISABLED_WITH_BATCH_DATA;
    }

    /**
     * 校验入库单仓位明细同一批次的生产/失效日期一致性（公用）。
     *
     * <p>批次身份与 WMS 外部批次对齐：系统批次号 + 外部批次号联合定位一个批次（含空批次号），
     * 同一批次内出现不同"生产日期+失效日期"组合即校验失败（44950）。新建型入库草稿系统批次
     * 统一为空，分组实际退化为外部批次号；继承型（质检拆分、盘盈）仓位携带既有系统批次号，
     * 同外部批次号不同系统批次的效期差异不误拦。供采购、生产、委外、其他入库保存与提交复用。</p>
     *
     * <p>调用契约：批次管理参数（IS_ENABLED_BATCH_MANAGEMENT）关闭时单据不管理批次，效期一致性
     * 无业务意义，且空外部批次号的仓位行会被合并分组、历史效期残值会误拦提交，调用方必须先判断
     * 批次开关，关闭时不得调用本方法。</p>
     *
     * @param positions      仓位明细集合，空集合直接通过
     * @param systemBatchNo  仓位行系统批次号取值函数
     * @param externalBatchNo 仓位行外部批次号取值函数
     * @param productionDate 仓位行生产日期取值函数
     * @param expiryDate     仓位行失效日期取值函数
     * @param productCode    产品编码，用于错误提示
     * @param <T>            仓位明细类型（各入库单 PositionSel 实体）
     */
    public static <T> void checkExternalBatchExpiry(Collection<T> positions,
                                                    Function<T, ?> systemBatchNo,
                                                    Function<T, ?> externalBatchNo,
                                                    Function<T, ?> productionDate,
                                                    Function<T, ?> expiryDate,
                                                    String productCode) {
        if (positions == null || positions.isEmpty()) {
            return;
        }
        Map<String, Set<String>> expiryByBatch = new HashMap<>();
        for (T position : positions) {
            String batchKey = Objects.toString(systemBatchNo.apply(position), "") + "|"
                    + Objects.toString(externalBatchNo.apply(position), "");
            String expiryPair = Objects.toString(productionDate.apply(position), "") + "|"
                    + Objects.toString(expiryDate.apply(position), "");
            Set<String> seen = expiryByBatch.computeIfAbsent(batchKey, key -> new HashSet<>());
            if (seen.add(expiryPair) && seen.size() > 1) {
                String batchNo = Objects.toString(externalBatchNo.apply(position), "");
                throw new ServiceException(WmsErrorCode.ENTRY_EXTERNAL_BATCH_EXPIRY_INCONSISTENT,
                        productCode, batchNo);
            }
        }
    }

    /**
     * 校验入库单仓位明细同一仓位外部批次号不重复（公用）。
     *
     * <p>仓位身份取仓位 id：启用仓位管理的仓库按仓位 id 分组；未启用仓位管理的仓库
     * 前端不传仓位 id（仓库级外部批次），统一归一为 0 仓位，校验退化为该产品行内外部
     * 批次号全局不重复，与录入弹窗未开启仓位时的查重口径一致。外部批次号去首尾空格后
     * 比较，空批次号不参与查重（同仓位允许多行空批次）。供采购、生产、委外、其他入库
     * 保存与提交复用。</p>
     *
     * <p>调用契约：与 {@link #checkExternalBatchExpiry} 相同，批次管理参数
     * （IS_ENABLED_BATCH_MANAGEMENT）关闭时单据不管理批次，调用方必须先判断批次开关，
     * 关闭时不得调用本方法。</p>
     *
     * @param positions       仓位明细集合，空集合直接通过
     * @param positionId      仓位行仓位 id 取值函数，可为 null（归一为 0 仓位）
     * @param externalBatchNo 仓位行外部批次号取值函数
     * @param <T>             仓位明细类型（各入库单 PositionSel 实体）
     */
    public static <T> void checkPositionExternalBatchDuplicate(Collection<T> positions,
                                                               Function<T, ?> positionId,
                                                               Function<T, ?> externalBatchNo) {
        if (positions == null || positions.isEmpty()) {
            return;
        }
        Set<String> seen = new HashSet<>();
        for (T position : positions) {
            String batchNo = Objects.toString(externalBatchNo.apply(position), "").trim();
            if (batchNo.isEmpty()) {
                continue;
            }
            String key = Objects.toString(positionId.apply(position), "0") + "|" + batchNo;
            if (!seen.add(key)) {
                throw new ServiceException(WmsErrorCode.ENTRY_POSITION_EXTERNAL_BATCH_DUPLICATE);
            }
        }
    }
}
