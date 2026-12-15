package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-04-24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -6996809166412887870L;

    @ApiModelProperty("文件对象")
    private transient MultipartFile file;

    @ApiModelProperty("是否关联业务")
    private Boolean isRelated;

    @ApiModelProperty("使用对象类型")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

}
