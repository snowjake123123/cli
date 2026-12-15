package com.huake.erp.print.doc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 一种单据的取数器：每张单据实现一个，注册为 Spring Bean
 *
 * @param <T> 这张单据的打印数据类型（标 @PrintDoc 的 record；几张单据共用时不标，由 docKey() 给出身份）
 * @author kian
 * @since 2026-11-02
 */
public interface PrintLoader<T extends Record> {

    /**
     * 打印数据类型
     *
     * @return 打印数据的 record 类型（一般标 @PrintDoc）
     */
    Class<T> type();

    /**
     * 单据身份（编码、数据根键）：默认取打印数据类型上的 @PrintDoc；几张单据共用一个打印数据类型时覆盖
     *
     * @return 单据身份
     */
    default DocKey docKey() {
        return DocKey.of(type());
    }

    /**
     * 单据类型（BizSourceBillTypeEnum），用于统一详情鉴权（数据权限）
     *
     * @return 单据类型
     */
    Integer billType();

    /**
     * 单据所属组织（打印前校验单据存在、属于当前组织）
     *
     * @param id 单据 ID
     * @return 组织 ID；单据不存在时 null
     */
    Long orgOf(Long id);

    /**
     * 取一张单据的打印数据；调用前已校验数据权限
     *
     * @param request 单据 ID、语言、模板用到的字段
     * @return 打印数据、共用部分要用的信息、附件
     */
    LoadedDoc<T> load(PrintRequest request);

    /**
     * 单据详情页用的数据：详情有、打印数据类型里没有的字段按路径从这里读（PrintFieldProfile）。模板用到这些字段时才查
     *
     * @param id 单据 ID
     * @return 详情数据；这张单据没有这类字段时为 null
     */
    default Object detail(Long id) {
        return null;
    }

    /**
     * 设计器搜索真实单据：范围与用户在列表页看到的一致（调用时已带上列表菜单的数据权限）
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<PrintRecordItem> records(PrintRecordQuery query);
}
