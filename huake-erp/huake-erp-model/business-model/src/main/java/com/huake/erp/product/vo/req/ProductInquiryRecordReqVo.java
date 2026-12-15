package com.huake.erp.product.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 询价单记录列表分页查询实体类
 *
 * @author rex
 * @since 2025-01-20
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "询价单记录列表分页查询实体类")
public class ProductInquiryRecordReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 2282317693022453971L;

    @ApiModelProperty(value = "产品id")
    private Long productId;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "创建时间排序 asc 升序 desc 降序")
    private String sheetTimeSort;
    
}
