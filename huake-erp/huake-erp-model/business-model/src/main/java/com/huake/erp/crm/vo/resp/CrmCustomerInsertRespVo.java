package com.huake.erp.crm.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户新增返回数据调整
 *
 * @author heyangyang
 * @since 2022-12-02
 */
@Getter
@Setter
public class CrmCustomerInsertRespVo implements Serializable {
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户名称")
    @TableField(exist = false)
    private String customerName;

    @ApiModelProperty("客户编码")
    @TableField(exist = false)
    private String customerCode;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建日期")
    @TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
