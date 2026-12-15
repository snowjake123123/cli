package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 附件上传成功后保存文件信息
 *
 * @author zhangfan
 * @since 2024-04-16
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadEndSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3673370505708068451L;

    @ApiModelProperty("上传文件信息")
    private List<SysFile> sysFiles;

    @ApiModelProperty("业务类型")
    private Integer objType;

    @ApiModelProperty("业务ID")
    private Long objId;

    @ApiModelProperty("是否业务关联")
    private Boolean isRelated;

}
