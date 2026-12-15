package com.huake.erp.system.util;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Objects;

/**
 * 金额工具类处理
 *
 * @author heyangyang
 * @since 2023-07-26
 */
@Slf4j
public final class AmountUtil {

    private AmountUtil() {

    }
    /**
     * 加
     *
     * @param nums 需要加的数据
     * @return 数据之和
     */
    public static BigDecimal add(BigDecimal... nums) {
        return Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 加
     *
     * @param nums 需要加的数据
     * @return 数据之和
     */
    public static BigDecimal addSevenPlaces(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        return setSevenDecimalPlaces(reduce);
    }

    /**
     * 减
     *
     * @param nums 需要相减的数据
     * @return 数据之差
     */
    public static BigDecimal subtract(BigDecimal... nums) {
        return Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal::subtract).orElse(BigDecimal.ZERO);
    }

    /**
     * 减
     *
     * @param nums 需要相减的数据
     * @return 数据之差
     */
    public static BigDecimal subtractSevenPlaces(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal::subtract).orElse(BigDecimal.ZERO);
        return setSevenDecimalPlaces(reduce);
    }

    /**
     * 乘100
     *
     * @return 数据之积
     */
    public static BigDecimal multiply100(BigDecimal num) {
        if (Objects.isNull(num)) {
            return null;
        }
        return num.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 乘
     *
     * @param scale 小数位数
     * @param nums  需要相乘的数据
     * @return 数据之积
     */
    public static BigDecimal multiply(int scale, BigDecimal... nums) {
        return Arrays.stream(nums).filter(ObjectUtil::isNotNull)
                .reduce((a, b) -> a.multiply(b).setScale(scale, RoundingMode.HALF_UP)).orElse(BigDecimal.ZERO);
    }

    /**
     * 乘
     *
     * @param nums 需要相乘的数据
     * @return 数据之积
     */
    public static BigDecimal multiply(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal::multiply).orElse(BigDecimal.ZERO);
        return setDecimal(reduce);
    }

    /**
     * 乘
     *
     * @param nums 需要相乘的数据
     * @return 数据之积
     */
    public static BigDecimal multiplyFourPlaces(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal::multiply).orElse(BigDecimal.ZERO);
        return setDecimal(reduce);
    }

    /**
     * 乘-保留7位小数
     *
     * @param nums 需要相乘的数据
     * @return 数据之积
     */
    public static BigDecimal multiplySevenPlaces(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal::multiply).orElse(BigDecimal.ZERO);
        return setSevenDecimalPlaces(reduce);
    }

    /**
     * 乘法结果格式化，根据小数位设置进行格式化计算结果
     *
     * @param nums 需要相乘的数据
     * @return 数据之积
     */
    public static BigDecimal formatMultiply(BigDecimal... nums) {
        BigDecimal result = Arrays.stream(nums).filter(ObjectUtil::isNotNull).reduce(BigDecimal::multiply).orElse(BigDecimal.ZERO);
        return DecimalFormatUtil.settingAmountFormat(result);
    }

    /**
     * 除
     *
     * @param scale 小数位数
     * @param nums  需要相除的数据
     * @return 数据之商
     */
    public static BigDecimal divide(int scale, BigDecimal... nums) {
        return Arrays.stream(nums)
                .reduce((a, b) -> a.divide(b, scale, RoundingMode.HALF_UP))
                .orElse(BigDecimal.ZERO);
    }

    /**
     * 除
     *
     * @param nums 需要相除的数据
     * @return 数据之商
     */
    public static BigDecimal divideFourPlaces(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums)
                .reduce((a, b) -> a.divide(b, NumberConstants.FOUR, RoundingMode.DOWN))
                .orElse(BigDecimal.ZERO);
        return setDecimal(reduce);
    }

    /**
     * 除-保留7位小数
     *
     * @param nums 需要相除的数据
     * @return 数据之商
     */
    public static BigDecimal divideSevenPlaces(BigDecimal... nums) {
        BigDecimal reduce = Arrays.stream(nums)
                .reduce((a, b) -> a.divide(b, NumberConstants.SEVEN, RoundingMode.DOWN))
                .orElse(BigDecimal.ZERO);
        return setSevenDecimalPlaces(reduce);
    }

    /**
     * 多参数 BigDecimal 除法（排除除零问题）
     *
     * @param nums 可变参数：第一个为被除数，后续为除数（支持链式除法：a ÷ b ÷ c ÷ ...）
     * @return 除法结果（保留4位小数，四舍五入），遇除零返回 BigDecimal.ZERO（可自定义）
     */
    public static BigDecimal divideOutZero(Integer scale, RoundingMode roundingMode, BigDecimal... nums) {
        // 1. 基础参数校验：scale/roundingMode为空时抛异常（必传参数）
        if (scale == null || roundingMode == null) {
            log.error("BigDecimal 除法失败：小数位数或舍入模式不能为空！");
            return BigDecimal.ZERO;
        }

        // 2. 空参数校验：无参数（nums=null/长度0）返回0
        if (nums == null || nums.length == 0) {
            log.warn("BigDecimal 除法失败：未传入任何参数！");
            return BigDecimal.ZERO;
        }

        // 3. 过滤null并标记原始参数是否为null（用于日志区分）
        BigDecimal[] validNums = new BigDecimal[nums.length];
        boolean allNull = true; // 标记是否所有参数都是null
        for (int i = 0; i < nums.length; i++) {
            validNums[i] = Objects.isNull(nums[i]) ? BigDecimal.ZERO : nums[i];
            if (nums[i] != null) {
                allNull = false;
            }
        }

        // 4. 全空参数校验：所有参数都是null → 返回0，不触发“除数为零”日志
        if (allNull) {
            log.warn("BigDecimal 除法失败：所有参数均为null！");
            return BigDecimal.ZERO;
        }

        // 5. 单参数处理：被除数单独存在（a ÷ 1），直接返回该数并保留小数位
        if (validNums.length == 1) {
            return validNums[0].setScale(scale, roundingMode);
        }

        // 6. 除零校验：仅校验非零的除数（真正的业务除数为零）
        for (int i = 1; i < validNums.length; i++) {
            BigDecimal divisor = validNums[i];
            if (BigDecimal.ZERO.compareTo(divisor) == 0) {
                // 区分“参数null转0”和“业务传0”的日志
                String originalParam = nums[i] == null ? "null(已转为0)" : nums[i].toString();
                log.error("BigDecimal 除法失败：除数为零！当前除数索引：{}，原始除数：{}，所有参数：{}",
                        i, originalParam, Arrays.toString(nums));
                return BigDecimal.ZERO; // 返回0而非null，避免调用方NPE
            }
        }

        // 7. 正常链式除法（a ÷ b ÷ c ÷ ...）
        BigDecimal result = Arrays.stream(validNums)
                .reduce((dividend, divisor) -> dividend.divide(divisor, scale, roundingMode))
                .orElse(BigDecimal.ZERO);

        // 8. 最终保留小数位（确保精度）
        return result.setScale(scale, roundingMode);
    }

    public static BigDecimal subtractLongContainNull(Long... nums) {
        // 1. 空参数校验：无参数返回 0
        if (nums == null || nums.length == 0) {
            return null;
        }

        // 2. 校验并过滤 null 元素（null 视为 0，避免 NPE）
        boolean hasIsNull = Arrays.stream(nums).anyMatch(Objects::isNull);
        if (hasIsNull) {
            return null;
        }
        return Arrays.stream(nums)
                .map(BigDecimal::valueOf)
                .reduce(BigDecimal::subtract)
                .orElse(BigDecimal.ZERO);
    }

    public static BigDecimal subtractContainNull(BigDecimal... nums) {
        // 1. 空参数校验：无参数返回 0
        if (nums == null || nums.length == 0) {
            return null;
        }

        // 2. 校验并过滤 null 元素（null 视为 0，避免 NPE）
        boolean hasIsNull = Arrays.stream(nums).anyMatch(Objects::isNull);
        if (hasIsNull) {
            return null;
        }
        return Arrays.stream(nums)
                .reduce(BigDecimal::subtract)
                .orElse(BigDecimal.ZERO);
    }

    public static BigDecimal addContainNull(BigDecimal... nums) {
        // 1. 空参数校验：无参数返回 0
        if (nums == null || nums.length == 0) {
            return null;
        }

        // 2. 校验并过滤 null 元素（null 视为 0，避免 NPE）
        boolean hasIsNull = Arrays.stream(nums).anyMatch(Objects::isNull);
        if (hasIsNull) {
            return null;
        }
        BigDecimal reduce = Arrays.stream(nums)
                .reduce(BigDecimal::add)
                .orElse(BigDecimal.ZERO);
        return setDecimal(reduce);
    }

    /**
     * 格式化除法，根据小数位设置进行格式化计算结果
     *
     * @param nums 需要相除的数据
     * @return 数据之商
     */
    public static BigDecimal formatDivide(BigDecimal... nums) {
        // 1. 空参数校验：无参数返回 0
        if (nums == null || nums.length == 0) {
            return null;
        }

        // 2. 校验并过滤 null 元素（null 视为 0，避免 NPE）
        boolean hasIsNull = Arrays.stream(nums).anyMatch(Objects::isNull);
        if (hasIsNull) {
            return null;
        }
        // 3.校验除数是否为0
        boolean hasZeroDivisor = Arrays.stream(nums).anyMatch(num -> BigDecimal.ZERO.compareTo(num) == 0);
        if (hasZeroDivisor) {
            return null;
        }
        BigDecimal result = Arrays.stream(nums)
                .reduce((a, b) -> a.divide(b, NumberConstants.SEVEN, RoundingMode.DOWN))
                .orElse(BigDecimal.ZERO);
        return DecimalFormatUtil.settingAmountFormat(result);
    }

    /**
     * 元转万元格式化，根据先转万元，小数位设置进行格式化，再转回元
     */
    public static BigDecimal yuanToWanFormatThenBackToYuan(BigDecimal num) {
        if (num == null) {
            return null;
        }
        // 元转万元的换算比例
        BigDecimal yuanToWan = divideOutZero(NumberConstants.SEVEN, RoundingMode.DOWN, num, NumberConstants.DECIMAL_TEN_THOUSAND);
        BigDecimal amountFormat = DecimalFormatUtil.settingAmountFormat(yuanToWan);
        return formatMultiply(amountFormat, NumberConstants.DECIMAL_TEN_THOUSAND);
    }

    /**
     * 设置参数
     *
     * @param num 数据
     * @return 小数点后几位统一
     */
    public static BigDecimal setDecimal(BigDecimal num) {
        if (Objects.isNull(num)) {
            return null;
        }
        return num.setScale(NumberConstants.FOUR, RoundingMode.HALF_UP);
    }

    /**
     * 设置参数
     *
     * @param num 数据
     * @return 小数点后两位统一
     */
    public static BigDecimal setDecimalTwoScale(BigDecimal num) {
        if (Objects.isNull(num)) {
            return null;
        }
        return num.setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
    }

    /**
     * 设置参数
     *
     * @param num 数据
     * @return 小数点后七位统一
     */
    public static BigDecimal setSevenDecimalPlaces(BigDecimal num) {
        if (Objects.isNull(num)) {
            return null;
        }
        return num.setScale(NumberConstants.SEVEN, RoundingMode.DOWN);
    }

    /**
     * 计算毛利率
     *
     * @param saleGuidancePrice     销售单价
     * @param purchaseGuidancePrice 采购单价
     * @return 百分比
     */
    public static BigDecimal grossMarginCalculation(BigDecimal saleGuidancePrice, BigDecimal purchaseGuidancePrice) {
        if (Objects.isNull(saleGuidancePrice)) {
            return null;
        }
        if (Objects.isNull(purchaseGuidancePrice) || BigDecimal.ZERO.compareTo(purchaseGuidancePrice) == NumberConstants.ZERO) {
            return null;
        }
        // 按前端公式 (1 - 采购价 / 销售价) * 100 的顺序计算，再应用组织金额参数。
        MathContext mathContext = new MathContext(NumberConstants.THIRTY, RoundingMode.HALF_UP);
        BigDecimal purchaseRate = purchaseGuidancePrice.divide(saleGuidancePrice, mathContext);
        BigDecimal grossMargin = BigDecimal.ONE.subtract(purchaseRate, mathContext)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED), mathContext);
        return DecimalFormatUtil.settingAmountFormat(grossMargin);
    }
    /**
     * 计算同比、环比数据
     *
     * @param current 本期数
     * @param last    上期数
     * @return 百分比
     */
    public static BigDecimal compareCalculation(BigDecimal current, BigDecimal last) {
        if (Objects.isNull(current)) {
            return null;
        }
        if (Objects.isNull(last) || BigDecimal.ZERO.compareTo(last) == NumberConstants.ZERO) {
            return null;
        }
        BigDecimal subtract = current.subtract(last);
        return subtract.divide(last, NumberConstants.FOUR, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
    }

    /**
     * 计算挑战系数
     *
     * @param challengeQuotaCal   挑战
     * @param performanceQuotaCal 业绩
     * @return 百分比
     */
    public static BigDecimal compareCalculationChallenge(BigDecimal challengeQuotaCal, BigDecimal performanceQuotaCal) {
        if (Objects.isNull(challengeQuotaCal) || Objects.isNull(performanceQuotaCal) || BigDecimal.ZERO.compareTo(performanceQuotaCal) == NumberConstants.ZERO) {
            return null;
        }
        return challengeQuotaCal.divide(performanceQuotaCal, NumberConstants.TWO, RoundingMode.HALF_UP);
    }

    /**
     * 将数据转换为Bigdecimal的值
     *
     * @param decimal1 数量1
     * @param decimal2 数量2
     * @return 数据
     */
    public static boolean compareGreater(BigDecimal decimal1, BigDecimal decimal2) {
        if (Objects.isNull(decimal1) || Objects.isNull(decimal2)) {
            decimal1 = BigDecimal.ZERO;
        }
        if (Objects.isNull(decimal2)) {
            decimal2 = BigDecimal.ZERO;
        }
        return decimal1.compareTo(decimal2) > 0;
    }

    /**
     * 计算完成率
     *
     * @param current 实际
     * @param quota   目标
     * @return 百分比
     */
    public static BigDecimal compareCompleteRate(BigDecimal current, BigDecimal quota) {
        if (Objects.isNull(current)) {
            return null;
        }
        if (Objects.isNull(quota) || BigDecimal.ZERO.compareTo(quota) == NumberConstants.ZERO) {
            return null;
        }
        BigDecimal divide = divideOutZero(NumberConstants.SEVEN, RoundingMode.DOWN, current, quota);
        return multiply100(divide);
    }

}
