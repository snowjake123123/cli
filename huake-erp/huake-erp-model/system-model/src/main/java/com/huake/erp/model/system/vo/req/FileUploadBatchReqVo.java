package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-04-24
 */
@Data

@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FileUploadBatchReqVo extends FileUploadReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -6996809166412887870L;

    @ApiModelProperty("文件对象")
    private transient MultipartFile[] fileArray;

}
