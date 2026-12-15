package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 物流结算单列表查询参数
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Data
@ToString
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class WmsSettlementListReq extends PageVO {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty(value = "单据日期-开始")
    private Date startTime;

    @ApiModelProperty(value = "单据日期-结束")
    private Date endTime;

    @ApiModelProperty(value = "单据状态 1-未完成 3-已完成")
    private List<Integer> billStatus;

    @ApiModelProperty("付款状态: 1-已付款 3-未付款")
    private List<Integer> paymentStatus;

    @ApiModelProperty("开票状态 0 未开票 1 部分开票 2 已开票")
    private List<Integer> invoicingStatus;

    @ApiModelProperty(value = "单据生成状态 0-未生成 1-生成申请单 2-生成费用报销单")
    private List<Integer> generatedOrderStatus;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("承运商集合")
    private List<String> carriers;

    @ApiModelProperty("制单人集合")
    private List<Long> creators;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(value = "排序字段", notes = "返回对象的字段名")
    private String sort;

    @ApiModelProperty(value = "排序方式", notes = "ASC-升序, DESC-降序")
    private String order;

    @ApiModelProperty("用户ID")
    private Long userId;
}
