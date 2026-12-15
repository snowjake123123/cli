package com.huake.erp.mail.vo.send;

import lombok.Getter;
import lombok.Setter;

import java.io.InputStream;
import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
public class ImageMailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private transient InputStream imageData;

    //"好好工作<img src=\"cid:abcd\">"
    private String imageCid;

    //like image/jpeg、image/bmp、image/gif
    private String mimeType;
}
