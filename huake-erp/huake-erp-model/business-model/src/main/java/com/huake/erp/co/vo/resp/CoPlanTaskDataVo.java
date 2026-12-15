package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 会议关联项列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议关联项列表响应实体类")
public class CoPlanTaskDataVo implements Serializable {

    @ApiModelProperty("数据类型")
    private String typeName;

    @ApiModelProperty("数据id")
    private Long id;

    @ApiModelProperty("主题")
    private String theme;

    @ApiModelProperty("关联类型1:会议 2:计划 3:任务 4:目标 5:纪要 6:决议 7:复盘")
    private Integer type;

}
