package com.huake.erp.mail.vo.send;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Map;

@Getter
@Setter
@ToString
@ApiModel(value = "MailSendImgVo", description = "发送邮件内嵌图片vo")
public class MailSendImgVo {

    @ApiModelProperty("文件对象")
    private MultipartFile file;

    @ApiModelProperty("文件对象")
    private String fileName;

    @ApiModelProperty(value = "邮件正文内嵌图片 k=文件名, v=inputStream", hidden = true)
    private Map<String, InputStream> imageMap;


}
