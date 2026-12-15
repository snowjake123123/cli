package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.sql.Timestamp;

/**
 * 库存-绑定记录(WmsInvBdRecord)表实体类
 *
 * @author wangkai
 * @since 2023-09-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_inv_bd_record")
@ApiModel(value = "WmsInvBdRecord", description = "库存-绑定记录")
public class WmsInvBdRecord extends WmsInvRecord {
    @Serial
    private static final long serialVersionUID = 566061048300769276L;

    @TableId(value = "bind_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long bindId;

    @ApiModelProperty(value = "冻结记录ID")
    private Long frzId;

    @ApiModelProperty(value = "是否有效")
    private Boolean isEnabled;

    @ApiModelProperty(value = "解绑时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Timestamp unBindTime;
}

