package com.huake.erp.model.edm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 *
 * @author jiangzc
 * @since 2024-07-05
 */
@Getter
@Setter
@ToString(callSuper = true)
public class EdmOuterCustomerUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3023154928633657991L;

    @ApiModelProperty(value = "群组id")
    private Long groupId;

    @ApiModelProperty(value = "群组名称")
    private String groupName;

    @ApiModelProperty(value = "群组类型")
    private Integer type = 1;

    @ApiModelProperty(value = "群组描述")
    private String description;

    @ApiModelProperty(value = "邮箱列表")
    private List<String> emailList;

}
