package com.huake.erp.product.vo.resp;


import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品附件信息表(PdAttachment)详情类
 *
 * @author kimi
 * @since 2023-02-08
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PdAttachmentPageVo", description = "产品附件信息表-详情")
public class PdAttachmentPageVo extends BaseVo {
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    private Long id;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 附件id
     */
    @ApiModelProperty("附件id")
    private Long fileId;
    /**
     * 附件地址
     */
    @ApiModelProperty("附件地址")
    private String filePath;
    /**
     * 附件类别，用以区分产品图库和产品关联文件，枚举维护：关联文件1,产品图库0
     */
    @ApiModelProperty("附件类别，用以区分产品图库和产品关联文件，枚举维护：关联文件1,产品图库0")
    private Integer attachmentType;
    /**
     * 文件类型
     */
    @ApiModelProperty("文件类型")
    private String fileType;
    /**
     * 文件名称
     */
    @ApiModelProperty("文件名称")
    private String fileName;
    /**
     * 文件大小
     */
    @ApiModelProperty("文件大小")
    private String fileSize;
}

