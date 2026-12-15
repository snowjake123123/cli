package com.huake.erp.bp.vo.resp;


import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务伙伴档案vo
 *
 * @author xiaokang
 * @since 2025-09-04
 */
@Data
public class BpArchivesVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 655529486263528330L;

    @ApiModelProperty("关联id")
    @TableField("obj_id")
    private Long objId;

    @ApiModelProperty("关联类型 枚举维护 0供货商 1承运商 2服务商")
    @TableField("obj_type")
    private Integer objType;

    @ApiModelProperty("联系时间")
    private Date contactTime;

    @ApiModelProperty("创建时间")
    private Date createTime;

}
