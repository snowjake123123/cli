package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 采购订单附件信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-15
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单附件信息响应实体类")
public class BizPurchaseOrderAttachmentRespVo implements Serializable {
    private static final long serialVersionUID = -1297939103106699357L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;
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
     * 附件名称
     */
    @ApiModelProperty("附件名称")
    private String fileRealName;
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
    /**
     * 附件路径
     */
    @ApiModelProperty("附件路径")
    private String filePath;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
