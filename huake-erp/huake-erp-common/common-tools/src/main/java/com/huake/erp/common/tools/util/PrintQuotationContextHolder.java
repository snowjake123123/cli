package com.huake.erp.common.tools.util;

import com.alibaba.ttl.TransmittableThreadLocal;
import com.huake.erp.business.vo.req.BizPrintQuotationListReqVo;

import java.util.List;

/**
 * 打印报价列表上下文holder
 * 用于在打印流程中传递前端选择的报价产品信息
 *
 * @author 杨海生
 * @since 2026-01-19
 */
public final class PrintQuotationContextHolder {

    private static final TransmittableThreadLocal<List<BizPrintQuotationListReqVo.InquiryProductItem>> CONTEXT_HOLDER = new TransmittableThreadLocal<>();

    private static final TransmittableThreadLocal<String> CREATE_TIME_SORT_HOLDER = new TransmittableThreadLocal<>();

    private PrintQuotationContextHolder() {
    }

    /**
     * 清除当前上下文
     */
    public static void clearContext() {
        CONTEXT_HOLDER.remove();
        CREATE_TIME_SORT_HOLDER.remove();
    }

    /**
     * 获取当前上下文
     *
     * @return 报价产品列表
     */
    public static List<BizPrintQuotationListReqVo.InquiryProductItem> getContext() {
        return CONTEXT_HOLDER.get();
    }

    /**
     * 设置上下文
     *
     * @param list 报价产品列表
     */
    public static void setContext(List<BizPrintQuotationListReqVo.InquiryProductItem> list) {
        CONTEXT_HOLDER.set(list);
    }

    /**
     * 设置产品排序方向
     *
     * @param createTimeSort asc-正序（默认） desc-倒序
     */
    public static void setCreateTimeSort(String createTimeSort) {
        CREATE_TIME_SORT_HOLDER.set(createTimeSort);
    }

    /**
     * 获取产品排序方向
     *
     * @return asc/desc，未设置时为 null（按正序处理）
     */
    public static String getCreateTimeSort() {
        return CREATE_TIME_SORT_HOLDER.get();
    }

}
