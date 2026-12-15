package com.huake.erp.model.system.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 刪除公用VO对象
 *
 * @author kimi
 * @since 2023-04-19
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "DeleteReqVo", description = "刪除公用VO对象")
public class DeleteReqVo {

    @NotEmpty(message = "{NotEmpty.DeleteReqVo.idList}")
    @ApiModelProperty("操作id")
    private List<Long> idList;

    @NotNull(message = "{NotNull.DeleteReqVo.tableNo}")
    @ApiModelProperty("模块标志 2客户3业务伙伴")
    private Integer tableNo;

}
