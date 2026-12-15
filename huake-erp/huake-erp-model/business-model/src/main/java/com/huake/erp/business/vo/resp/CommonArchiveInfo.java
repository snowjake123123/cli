package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 公用档案信息
 *
 * @author xiaokang
 * @since 2026-05-29
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
public class CommonArchiveInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1729256361283569L;

    @ApiModelProperty("档案类型 (BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:服务商")
    private String archivesType;

    @ApiModelProperty("档案类型 (BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:服务商")
    private Integer sourceBillType;

    @ApiModelProperty("档案id")
    private Long archivesId;

    @ApiModelProperty("档案名称")
    private String archivesName;

    @ApiModelProperty("档案编码")
    private String archivesCode;

    @ApiModelProperty("档案状态")
    private Integer archivesStatus;

}
