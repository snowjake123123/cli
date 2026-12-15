package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 客户删除类
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmDelVo", description = "客户删除实体类")
public class CrmDelVo implements Serializable {

    /**
     * 客户id集合
     */
    @NotEmpty(message = "{NotEmpty.CrmDelVo.customerIds}")
    @ApiModelProperty("客户id集合")
    @CustomerId
    @NotNull(message = "{NotNull.CrmDelVo.customerIds}")
    @Size(min = 1, message = "{Size.CrmDelVo.customerIds}")
    private List<Long> customerIds;


    /**
     * 删除原因
     */
    @ApiModelProperty("删除原因")
    @Reason
    @Size(max = 512, message = "{Size.CrmDelVo.reason}")
    private String reason;

    /**
     * 删除是否需要权限判断
     */
    @ApiModelProperty(value = "删除是否需要权限判断", hidden = true)
    private Boolean authority;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty("回收站类型：0 正常数据 1 回收站数据 2 合并的回收站数据,不能被删除")
    private Integer recycleType;

    /**
     * 删除入口
     */
    @ApiModelProperty("删除入口：0 客户列表 1 合并客户 ")
    private Integer deleteType;
}
