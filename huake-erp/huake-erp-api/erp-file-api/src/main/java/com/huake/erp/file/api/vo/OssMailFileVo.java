package com.huake.erp.file.api.vo;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.InputStream;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
@ApiModel(value = "邮件文件需要用的转换vo")
public class OssMailFileVo {
    /**
     * 外网地址
     */
    private String outPath;

    /**
     * 文件流
     */
    private InputStream fileInputStream;

    /**
     * 文件名称
     */
    private String fileName;
    /**
     * 文件拓展名称
     */
    private String fileExt;
    
    /**
     * 文件访问URL
     */
    private String fileUrl;
}
