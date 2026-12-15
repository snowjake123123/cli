package com.huake.erp.file.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * 名片图片的 BMP 类型与大小写后缀。
 *
 * @author kian
 */
public class MimeTypesTest {
    @Test
    public void resolvesBmp() {
        assertEquals("image/bmp", MimeTypes.getInstance().getMimeTypes("card.BMP"));
    }
}
