package com.huake.erp.business.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 通知公告下拉选项
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Getter
@Setter
@ApiModel("通知公告下拉选项")
public class AnnouncementOptionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "选项值")
    private Integer value;

    @ApiModelProperty(value = "选项名称")
    private String label;

    /**
     * 无参构造（供序列化）
     */
    public AnnouncementOptionVo() {
    }

    /**
     * 全参构造
     *
     * @param value 选项值
     * @param label 选项名称
     */
    public AnnouncementOptionVo(Integer value, String label) {
        this.value = value;
        this.label = label;
    }
}
