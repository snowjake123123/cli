package com.huake.erp.flashnote.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 云记关联对象检索结果
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("关联对象检索结果")
public class FlashNoteTargetResp implements Serializable {

    @ApiModelProperty("对象类型")
    private String objectType;

    @ApiModelProperty("类型名称")
    private String typeName;

    @ApiModelProperty("对象id")
    private Long objectId;

    @ApiModelProperty("对象名称")
    private String objectName;

    @ApiModelProperty("补充说明（客户编号/供应商编号等）")
    private String extra;

    public FlashNoteTargetResp() {
    }

    public FlashNoteTargetResp(String objectType, String typeName, Long objectId, String objectName, String extra) {
        this.objectType = objectType;
        this.typeName = typeName;
        this.objectId = objectId;
        this.objectName = objectName;
        this.extra = extra;
    }
}
