package com.huake.erp.common.tools.util;

import lombok.Getter;
import lombok.Setter;

/**
 * 打印上下文参数对象
 * <p>所有打印时需要额外传递的参数统一收纳此处，以后扩展字段只需在此类添加属性，无需新建 ContextHolder。</p>
 *
 * @author 杨海生
 * @since 2026-03-03
 */
@Getter
@Setter
public class PrintContext {

    /**
     * 版本号：按历史版本打印时传入，例如：V1、V2
     */
    private String versionStr;

    /**
     * 打印方向：1=竖排(portrait)，2=横排(landscape)
     * <p>来源于用户在单据打印设置中的配置，优先级高于业务逻辑中默认的 landscapeMode</p>
     */
    private Integer printOrientation;

    /**
     * 本次打印是否输出PDF：true时富文本字段保留白名单HTML并包裹还原标记，打印引擎还原后交由iText渲染样式；
     * false或空表示输出Excel/Word文件，富文本转纯文本，避免HTML源码进入单元格
     */
    private Boolean pdfOutput;
}
