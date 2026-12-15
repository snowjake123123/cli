package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 会议参会人员列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-03
 */
@Getter
@Setter
@ToString
@ApiModel("会议参会人员列表响应实体类")
public class CoConferenceUserInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1217420065409037952L;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("英文名")
    private String enName;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("接收状态")
    private Boolean readStatus;

}
