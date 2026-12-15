package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 出口订单唛头信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString
@TableName("biz_export_mark")
@EqualsAndHashCode
@ApiModel(value = "BizExportMark对象", description = "出口订单唛头信息")
public class BizExportMark implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long exportOdId;

    /**
     * 正唛描述
     */
    @ApiModelProperty(value = "正唛描述")
    @Size(max = 1000, message = "{Size.BizExportMark.frontMarkDescription}")
    private String frontMarkDescription;

    /**
     * 侧唛描述
     */
    @ApiModelProperty(value = "侧唛描述")
    @Size(max = 1000, message = "{Size.BizExportMark.sideMarkDescription}")
    private String sideMarkDescription;

    /**
     * 租户
     */
    @ApiModelProperty(value = "租户")
    private Long tenantId;

}
