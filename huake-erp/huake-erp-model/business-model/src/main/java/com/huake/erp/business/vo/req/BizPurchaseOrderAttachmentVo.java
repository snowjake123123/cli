package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 采购订单相关附件信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-15
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单相关附件信息实体类")
public class BizPurchaseOrderAttachmentVo implements Serializable {
    private static final long serialVersionUID = -1776162578036130429L;

    /**
     * 采购订单id;报价单主键id
     */
    @ApiModelProperty("采购订单id")
    private Long purchaseId;
    /**
     * 附件id
     */
    @ApiModelProperty("附件id")
    private Long fileId;
    /**
     * 附件类型
     */
    @ApiModelProperty("附件类型")
    private String fileType;
    /**
     * 附件大小
     */
    @ApiModelProperty("附件大小")
    private String fileSize;

}
