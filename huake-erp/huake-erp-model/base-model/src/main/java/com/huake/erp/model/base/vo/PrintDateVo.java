package com.huake.erp.model.base.vo;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
public class PrintDateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6283165146027553859L;

    /**
     * 文件下载地址
     */
    private String url;
    private Long fileId;
    /**
     * 文件名
     */
    private String fileName;

}
