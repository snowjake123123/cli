package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 订单附件新增实体类
 *
 * @author jiangzc
 * @since 2023-03-10
 */

@Getter
@Setter
@ToString
@ApiModel("订单附件新增实体类")
public class BizDomesticOrderAttachmentAdd {

    @ApiModelProperty(value = "主键id")
    private Long id;
    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long orderId;
    /**
     * 附件id
     */
    @ApiModelProperty(value = "附件id")
    private Long fileId;
    /**
     * 文件类型
     */
    @ApiModelProperty(value = "文件类型")
    private String fileType;
}
