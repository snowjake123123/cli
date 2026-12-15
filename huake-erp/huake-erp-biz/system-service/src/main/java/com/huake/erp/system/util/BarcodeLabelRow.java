package com.huake.erp.system.util;

import com.google.zxing.BarcodeFormat;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 条码标签 PDF 渲染行模型：一行对应一张标签，携带条码内容与名称文本行。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@Getter
@Setter
public class BarcodeLabelRow {

    /** 条码内容（渲染条码图片与条码号文字） */
    private String barcodeContent;

    /** 条码码制（EAN_13 / ITF / CODE_128 等 zxing 格式） */
    private BarcodeFormat barcodeFormat;

    /** 条码号下方的名称文本行（从上到下依次渲染） */
    private List<String> nameLines;
}
