package com.huake.erp.business.enums;

import com.huake.erp.product.enums.SupplierTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 备货方式  0-库存 1-采购 2-生产
 *
 * @author kimi
 * @since 2023-04-04
 **/
@Getter
@AllArgsConstructor
public enum BizPdStockUpEnum {
    REPERTORY(0, "库存", "BizPdStockUpEnum.REPERTORY"),
    PURCHASE(1, "采购", "BizPdStockUpEnum.PURCHASE"),
    PRODUCTION(2, "生产", "BizPdStockUpEnum.PRODUCTION"),
    REPERTORY_PURCHASE(3, "库存+采购", "BizPdStockUpEnum.REPERTORY_PURCHASE"),
    REPERTORY_PRODUCTION(4, "库存+生产", "BizPdStockUpEnum.REPERTORY_PRODUCTION"),
    OUTSOURCING(5, "委外", "BizPdStockUpEnum.OUTSOURCING"),
    REPERTORY_OUTSOURCING(6, "库存+委外", "BizPdStockUpEnum.REPERTORY_OUTSOURCING");

    public static final List<Integer> EXIST_REPERTORY_TYPE = Arrays.asList(REPERTORY.getStockUp(),
            REPERTORY_PURCHASE.getStockUp(), REPERTORY_PRODUCTION.getStockUp(), REPERTORY_OUTSOURCING.getStockUp());

    public static final List<Integer> ONLY_TYPE = Arrays.asList(REPERTORY.getStockUp(), PURCHASE.getStockUp(), PRODUCTION.getStockUp());

    private static final Map<Integer, BizPdStockUpEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizPdStockUpEnum::getStockUp,
                    Function.identity()));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizPdStockUpEnum::getStockUpName, BizPdStockUpEnum::getStockUp));

    private final Integer stockUp;

    private final String stockUpName;
    private final String i18nKey;

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        return Optional.ofNullable(KEY_MAP.get(type)).map(BizPdStockUpEnum::getStockUpName).orElse(null);
    }

    /**
     * @param type 类型
     * @return 值
     */
    public static String getI18nKeyByType(Integer type) {
        return Optional.ofNullable(KEY_MAP.get(type)).map(BizPdStockUpEnum::getI18nKey).orElse(null);
    }

    /**
     * 入库类型 库存 | 库存+采购 | 库存+生产 | 库存 + 委外
     *
     * @return 入库的类型
     */
    public static List<Integer> warehousingStockUp() {
        return Arrays.asList(REPERTORY.getStockUp(), REPERTORY_PURCHASE.getStockUp(), REPERTORY_PRODUCTION.getStockUp(), REPERTORY_OUTSOURCING.getStockUp());
    }

    /**
     * 入库类型（含采购的） 采购 | 库存+采购
     *
     * @return 入库的类型
     */
    public static List<Integer> purchaseStockUp() {
        return Arrays.asList(PURCHASE.getStockUp(), REPERTORY_PURCHASE.getStockUp());
    }

    /**
     * 入库类型（含生产的）  生产 | 库存+生产
     *
     * @return 入库的类型
     */
    public static List<Integer> productionStockUp() {
        return Arrays.asList(PRODUCTION.getStockUp(), REPERTORY_PRODUCTION.getStockUp());
    }

    /**
     * 入库类型(含委外) 委外 | 库存+委外
     *
     * @return 入库的类型
     */
    public static List<Integer> outsourcingStockUp() {
        return Arrays.asList(REPERTORY_OUTSOURCING.getStockUp(), OUTSOURCING.stockUp);
    }

    /**
     * 入库类型（所有方式） 库存 | 库存+采购 | 库存+生产
     *
     * @return 入库的类型
     */
    public static List<Integer> allStockUp() {
        return Arrays.asList(REPERTORY.getStockUp(), PRODUCTION.getStockUp(), PURCHASE.getStockUp(), REPERTORY_PURCHASE.getStockUp(), REPERTORY_PRODUCTION.getStockUp(),
                OUTSOURCING.stockUp, REPERTORY_OUTSOURCING.getStockUp());
    }

    /**
     * 入库类型 纯库存
     *
     * @return 入库的类型
     */
    public static List<Integer> repertoryStockUp() {
        return Collections.singletonList(REPERTORY.getStockUp());
    }

    /**
     * 部分入库状态 库存 + 采购 | 库存 + 生产 | 库存 + 委外
     */
    public static List<Integer> partialStockUp() {
        return Arrays.asList(REPERTORY_PURCHASE.getStockUp(), REPERTORY_PRODUCTION.getStockUp(), REPERTORY_OUTSOURCING.getStockUp());
    }

    /**
     * @param name 值
     * @return 类型
     */
    public static Integer getTypeByName(String name) {
        return VALUE_MAP.get(name);
    }

    /**
     * 判断描述是否存在
     */
    public static boolean exists(String desc) {
        return VALUE_MAP.containsKey(desc);
    }


    private static final Map<Integer, Integer> SUPPLIER_TYPE_TO_STOCK_UP = Map.of(
            SupplierTypeEnum.PURCHASE.getType(), PURCHASE.getStockUp(),
            SupplierTypeEnum.MANUFACTURER.getType(), PRODUCTION.getStockUp(),
            SupplierTypeEnum.OUTSOURCING.getType(), OUTSOURCING.getStockUp()
    );
    /**
     * 根据供货商类型获取供货类型
     *
     * @param supplierType 供货商类型 0 :采购单位 1：生产单位 2:委外单位
     * @return 供货类型
     */
    public static Integer convertToStockUp(Integer supplierType) {
        return SUPPLIER_TYPE_TO_STOCK_UP.get(supplierType);
    }
}
