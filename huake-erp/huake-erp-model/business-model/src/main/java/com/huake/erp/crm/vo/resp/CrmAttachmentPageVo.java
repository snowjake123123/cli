package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmAttachmentPageVo", description = "客户开票信息返回对象")
public class CrmAttachmentPageVo extends BaseVo {

    @ApiModelProperty("客户编码")
    private Long fileId;

    @ApiModelProperty("文件名称")
    private String fileName;

    @ApiModelProperty
    private String filePath;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("备注")
    private String remarks;

}
