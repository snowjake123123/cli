package com.huake.erp.business.print.enity;

import lombok.Data;

/**
 * 图片信息
 *
 * @author heyangyang
 * @since 2024-03-06
 */

@Data
public class ImageInfo {

    /**
     * 文档源内容  {{xxx.zzz_100_200}}
     */
    private String source;

    /**
     * 字段名称  xxx.zzz
     */
    private String filed;

    /**
     * 图片字段名称  xxx.zzz_100_200
     */
    private String imageField;

    /**
     * 图片地址  <a href="http://aaa.com/a.png">...</a>
     */
    private String imagePath;

}
