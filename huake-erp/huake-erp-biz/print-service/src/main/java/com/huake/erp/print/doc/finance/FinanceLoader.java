package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.doc.DocKey;
import com.huake.erp.print.doc.PrintLoader;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 财务单据取数器的公共部分：共用打印数据类型 {@link FinanceBillPrint}，根键 fin；每张单据给出自己的单据编码。
 *
 * @author kian
 * @since 2026-11-07
 */
public abstract class FinanceLoader implements PrintLoader<FinanceBillPrint> {

    /** 财务单据的数据根键 */
    public static final String KEY = "fin";
    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private PrintEnglish english;

    /**
     * 单据编码（sys_rule_bill.bill_code）
     *
     * @return 单据编码
     */
    protected abstract String code();

    @Override
    public final Class<FinanceBillPrint> type() {
        return FinanceBillPrint.class;
    }

    @Override
    public final DocKey docKey() {
        return new DocKey(code(), KEY);
    }


    /**
     * 补上英文：申请人、部门、类别、结算方式，明细的项目和单位（按名称找英文名）
     *
     * @param data 只有中文的打印数据
     * @return 带英文的打印数据
     */
    protected FinanceBillPrint english(FinanceBillPrint data) {
        List<FinanceLine> lines = CollUtil.emptyIfNull(data.lines());
        Map<String, String> dict = english.dictByName(Stream.concat(Stream.of(data.kind(), data.settlement()), lines.stream().map(FinanceLine::item)).toList());
        Map<String, String> units = english.units(lines.stream().map(FinanceLine::unit).toList());
        return data.english(english.usersByName(Stream.of(data.applicant()).toList()), english.deptsByName(Stream.of(data.dept()).toList()), dict,
                lines.stream().map(l -> l.english(dict, units)).toList());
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
     * 校验业务返回结果成功且数据非空：单据不存在抛出 PRINT_DOC_NOT_FOUND，其他业务失败透传对应错误码
     *
     * @param result 业务返回结果
     * @param <T>    数据类型
     * @return 非空数据
     */
    protected static <T> T requireSuccess(BaseResult<T> result) {
        if (result == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        if (!result.isSuccess()) {
            int code = result.getCode();
            if (code == FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST.getCode()
                    || code == FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS.getCode()
                    || code <= 0 || CharSequenceUtil.isBlank(result.getMsg())) {
                throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
            }
            throw new ServiceException(result.errorCode());
        }
        if (result.getData() == null) {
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
