package com.huake.erp.business.service.print;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 标签渲染载体：一条标签的标题、副标题、条码图与内容键值对。
 * <p>
 * 标题/副标题由调用方按各自的长度规则装配，渲染器不再截断；副标题为空时样式的副标题行自动省略。
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LabelPrintView {

    /**
     * 标签主标题（如产品名称、资产名称）
     */
    private String title;

    /**
     * 标签副标题（如产品英文名称），为空则不渲染
     */
    private String subtitle;

    /**
     * 条码图片 Base64（一维码或二维码），为空则退化成无条码样式
     */
    private String barcodeImage;

    /**
     * 标签内容，key 为已翻译好的字段名，按插入顺序渲染
     */
    private Map<String, String> labelData = new LinkedHashMap<>();

    public LabelPrintView(String title, String subtitle, String barcodeImage) {
        this.title = title;
        this.subtitle = subtitle;
        this.barcodeImage = barcodeImage;
    }
}
