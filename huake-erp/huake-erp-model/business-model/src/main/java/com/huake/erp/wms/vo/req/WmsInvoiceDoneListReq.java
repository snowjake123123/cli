package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 出运计划单已完成列表查询
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Data
@ToString
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceDoneListReq", description = "出运计划单已完成查询入参 VO")
public class WmsInvoiceDoneListReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 4336878839747480663L;

    @ApiModelProperty(value = "单据日期-开始")
    private Date startTime;

    @JsonIgnore
    private Long billDateStart;

    @ApiModelProperty(value = "单据日期-结束")
    private Date endTime;

    @JsonIgnore
    private Long billDateEnd;

    @ApiModelProperty(value = "源单类型")
    private List<Integer> saleTypeList;

    @ApiModelProperty(value = "排序字段", notes = "返回对象的字段名")
    private String sort;

    @ApiModelProperty(value = "排序方式", notes = "ASC-升序, DESC-降序")
    private String order;

    @ApiModelProperty(value = "运输方案 1 有 2 无")
    private List<Integer> transPlanList;

    @ApiModelProperty(value = "发货类型 1 工厂直发 2 非工厂直发 3 合并发货 4 非合并发货")
    private List<Integer> invoiceShippingTypeList;

    @ApiModelProperty(value = "合并单 1 合并单 0 普通单", hidden = true)
    private List<Integer> invoiceTypeList;
    
    @ApiModelProperty(hidden = true)
    private List<Long> invoiceIds;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(value = "制单人id")
    private List<Long> creatorIds;

    @ApiModelProperty(value = "运输方案 true 有 false 无", hidden = true)
    private Boolean transPlan;

    /**
     * 添加合并发货列表
     *
     * @param invoiceType 合并单 1 合并单 0 普通单
     */
    public void addInvoiceTypeList(Integer invoiceType) {
        if (invoiceTypeList == null) {
            invoiceTypeList = new ArrayList<>();
        }
        invoiceTypeList.add(invoiceType);
    }

}


