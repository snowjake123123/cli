package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * AI 云记关联请求（可多处关联）
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Data
@ApiModel("AI 云记关联请求")
public class FlashNoteRelateReq implements Serializable {

    @ApiModelProperty("AI 云记id")
    private Long noteId;

    @ApiModelProperty("关联目标列表")
    private List<Item> relations;

    @Data
    @ApiModel("关联目标")
    public static class Item implements Serializable {

        @ApiModelProperty("对象类型")
        private String objectType;

        @ApiModelProperty("对象id（必须在当前用户的数据权限范围内，名称以库里的为准）")
        private Long objectId;
    }
}
