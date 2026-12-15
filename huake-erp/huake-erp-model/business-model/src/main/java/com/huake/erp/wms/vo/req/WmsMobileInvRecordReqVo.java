package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 手机端-库存余额出入库记录分页查询入参。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额出入库记录分页查询入参")
public class WmsMobileInvRecordReqVo extends PageVO {

    /**
     * SKU产品id
     */
    @NotNull(message = "{NotNull.WmsMobileInvRecordReqVo.skuPdId}")
    @ApiModelProperty(value = "SKU产品id", required = true)
    private Long skuPdId;

    /**
     * 仓库id，可空，为空时查全部仓库
     */
    @ApiModelProperty(value = "仓库id，可空，为空时查全部仓库")
    private Long whsId;

    /**
     * 记录类型：1 入库，5 出库；为空时查全部
     */
    @ApiModelProperty(value = "记录类型：1 入库，5 出库；为空时查全部")
    private List<Integer> typeList;

    /**
     * 关键词，匹配单据编号
     */
    @ApiModelProperty(value = "关键词，匹配单据编号")
    private String keyword;

    /**
     * 系统批次号，模糊匹配
     */
    @ApiModelProperty(value = "系统批次号，模糊匹配")
    private String systemBatchNo;

    /**
     * 外部批次号，模糊匹配
     */
    @ApiModelProperty(value = "外部批次号，模糊匹配")
    private String externalBatchNo;
}
