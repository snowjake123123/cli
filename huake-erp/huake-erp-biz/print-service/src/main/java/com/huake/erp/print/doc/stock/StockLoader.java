package com.huake.erp.print.doc.stock;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.doc.DocKey;
import com.huake.erp.print.doc.PrintLoader;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * 出入库单取数器的公共部分：共用打印数据类型 {@link StockBillPrint}，根键 stock；每张单据给出自己的单据编码。
 *
 * @author kian
 * @since 2026-11-07
 */
public abstract class StockLoader implements PrintLoader<StockBillPrint> {

    /** 出入库单的数据根键 */
    public static final String KEY = "stock";
    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintEnglish english;

    /**
     * 单据编码（sys_rule_bill.bill_code）
     *
     * @return 单据编码
     */
    protected abstract String code();

    @Override
    public final Class<StockBillPrint> type() {
        return StockBillPrint.class;
    }

    @Override
    public final DocKey docKey() {
        return new DocKey(code(), KEY);
    }


    /**
     * 件数：数量 ÷ 每件数量，向上取整（与旧版入库单打印一致）；没有每件数量时为空
     *
     * @param qty          数量
     * @param packageCount 每件数量
     * @return 件数
     */
    protected static BigDecimal cartons(BigDecimal qty, BigDecimal packageCount) {
        if (qty == null || packageCount == null || packageCount.signum() == 0 || qty.signum() <= 0) {
            return null;
        }
        return qty.divide(packageCount, 0, RoundingMode.UP);
    }

    /**
     * 合计
     *
     * @param lines 产品明细
     * @param f     取哪一项
     * @return 合计
     */
    protected static BigDecimal sum(List<StockLine> lines, Function<StockLine, BigDecimal> f) {
        return lines.stream().map(f).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 金额：数量 × 单价
     *
     * @param qty   数量
     * @param price 单价
     * @return 金额
     */
    protected static BigDecimal amount(BigDecimal qty, BigDecimal price) {
        return qty == null || price == null ? null : qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 明细补上英文：按产品编码取产品档案的英文名称、型号、规格、计量单位；包装单位按计量单位英文名
     *
     * @param lines 只有中文的明细
     * @return 带英文的明细
     */
    protected List<StockLine> english(List<StockLine> lines) {
        if (lines.isEmpty()) {
            return lines;
        }
        Map<String, PrintEnglish.Product> products = english.productsByCode(lines.stream().map(StockLine::productCode).toList());
        Map<String, String> units = english.units(lines.stream().flatMap(l -> Stream.of(l.unit(), l.packageUnit())).toList());
        return lines.stream().map(l -> l.english(products.get(l.productCode()), units)).toList();
    }

    /**
     * 抬头补上人员英文名（仓库管理员、跟单员、协作人；按姓名找用户英文名）
     *
     * @param data 只有中文的打印数据
     * @return 带英文的打印数据
     */
    protected StockBillPrint english(StockBillPrint data) {
        return data.english(english.usersByName(Stream.of(data.keeper(), data.follower(), data.cooperation()).toList()));
    }

    /**
     * 产品图片地址（模板用到才取）
     *
     * @param path      图片路径
     * @param withImage 是否需要
     * @return 地址
     */
    protected String image(String path, boolean withImage) {
        return withImage ? imageService.url(path) : null;
    }

    /**
     * 日期显示
     *
     * @param date 日期
     * @return yyyy-MM-dd
     */
    protected static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }

    /**
     * 校验详情返回结果非空，失败或无数据时抛出单据不存在异常
     *
     * @param result 业务详情返回结果
     * @param <T>    详情类型
     * @return 非空详情数据
     */
    protected static <T> T requireDetail(BaseResult<T> result) {
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        return result.getData();
    }

    /**
     * 校验主表对象非空，为空时抛出单据不存在异常
     *
     * @param base 主表对象
     * @param <T>  主表类型
     * @return 非空主表对象
     */
    protected static <T> T requireBase(T base) {
        if (base == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        return base;
    }

    /**
     * 单据类型枚举值转中文名称，未匹配时返回 null
     *
     * @param type 单据类型枚举值
     * @return 中文名称，无匹配时为 null
     */
    protected static String billTypeDesc(Integer type) {
        if (type == null) {
            return null;
        }
        String desc = BizSourceBillTypeEnum.getDescByValue(type);
        return CharSequenceUtil.isBlank(desc) ? null : desc;
    }
}
