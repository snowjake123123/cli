package com.huake.erp.bp.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;

/**
 * 供货商相关记录查询入参
 *
 * @author jiangzc
 * @since 2023-04-17
 **/

@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@ApiModel("供货商成交记录查询入参")
public class BpSupplierRecordVo extends PageVO implements Serializable {
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.BpSupplierRecordVo.supplierId}")
    private Long supplierId;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty("供货商成交记录查询-高级搜索")
    private AdvancedSearch searchCriteria;

    /**
     * 高级搜索内部类
     *
     * @author jiangzc
     * @since 2023-04-18
     */
    @Getter
    @Setter
    @ApiModel("高级搜索内部类")
    public static class AdvancedSearch implements Serializable {


    }
}
