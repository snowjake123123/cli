package com.huake.erp.system.util;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-31
 */
public final class DecimalFormatUtil {

    public static final String AMOUNT_SETTING_KEY = "AMOUNT_SETTING_KEY";

    private DecimalFormatUtil() {

    }

    /**
     * 根据系统设置格式化金额
     *
     * @param beforeDecimalValue 待处理的金额
     *                           decimalDigit 小数位数（根据系统设置获取）
     *                           decimalRuleType 保留规则（根据系统设置获取）
     *                           保留规则选项(1.指定小数位-不四舍五入（直接舍弃-小位数）,2.指定小数位-四舍五入,3.指定小数位-向上进位（大于零直接进位+1）)
     * @return 格式化后金额
     */
    public static BigDecimal settingAmountFormat(BigDecimal beforeDecimalValue) {
        if (Objects.isNull(beforeDecimalValue)) {
            return null;
        }

        // 检查输入金额是否为零
        if (BigDecimal.ZERO.compareTo(beforeDecimalValue) == 0) {
            return BigDecimal.ZERO;
        }

        // 获取系统配置
        SysDecimalRespVo config = SystemConfigCache.getConfig(AMOUNT_SETTING_KEY);
        return setBigDecimalScale(beforeDecimalValue, config);
    }

    public static BigDecimal settingAmountFormatForPrint(BigDecimal beforeDecimalValue) {
        if (Objects.isNull(beforeDecimalValue)) {
            return null;
        }

        // 获取系统配置
        SysDecimalRespVo config = SystemConfigCache.getConfig(AMOUNT_SETTING_KEY);
        return setBigDecimalScale(beforeDecimalValue, config);
    }

    public static BigDecimal setBigDecimalScale(BigDecimal beforeDecimalValue, SysDecimalRespVo config) {
        if (Objects.isNull(config) || Objects.isNull(beforeDecimalValue)) {
            return beforeDecimalValue;
        }

        BigDecimal result = getBigDecimal(beforeDecimalValue, config);

        // 如果结果为零，则向上进位以保留有效数据
        if (BigDecimal.ZERO.compareTo(result) == 0) {
            return beforeDecimalValue.setScale(config.getDecimalDigit(), RoundingMode.UP);
        }

        return result;
    }

    public static String settingAmountFormat4Str(BigDecimal beforeDecimalValue) {
        if (Objects.isNull(beforeDecimalValue)) {
            beforeDecimalValue = BigDecimal.ZERO;
        }

        // 获取系统配置
        SysDecimalRespVo config = SystemConfigCache.getConfig(AMOUNT_SETTING_KEY);
        if (Objects.isNull(config)) {
            return beforeDecimalValue.toString();
        }

        Boolean zeroSwitch = config.getZeroSwitch();
        Integer decimalDigit = config.getDecimalDigit();
        if (zeroSwitch) {
            BigDecimal stripped = beforeDecimalValue.stripTrailingZeros();
            int currentScale = stripped.scale();
            if (currentScale < decimalDigit) {
                stripped = stripped.setScale(decimalDigit, RoundingMode.UNNECESSARY);
            }
            return stripped.toPlainString();
        } else {
            return beforeDecimalValue.stripTrailingZeros().toPlainString();
        }
    }

    @NotNull
    private static BigDecimal getBigDecimal(BigDecimal beforeDecimalValue, SysDecimalRespVo config) {
        Integer decimalDigit = config.getDecimalDigit();
        Integer decimalRuleType = config.getDecimalRuleType();

        // 根据保留规则处理金额
        return switch (decimalRuleType) {
            case 1 -> // 截断
                    beforeDecimalValue.setScale(decimalDigit, RoundingMode.DOWN);
            case 2 -> // 四舍五入
                    beforeDecimalValue.setScale(decimalDigit, RoundingMode.HALF_UP);
            case 3 -> // 向上进位
                    beforeDecimalValue.setScale(decimalDigit, RoundingMode.UP);
            default -> throw new ServiceException(AdminErrorCode.E16700);
        };
    }

}
