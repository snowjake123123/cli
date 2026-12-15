package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 归还单「关联领用单」放大镜响应：只回审核通过且未归还完（return_status≠2）的领用单
 * <p>
 * 明细由前端二次调 {@code GET asset/receive/{id}} 或放大镜选资产接口取，本响应只出头行，
 * 与采购单放大镜（{@code AssetPurchaseSelectResp}）同一口径，避免服务间循环依赖。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveSelectResp", description = "归还单关联领用单放大镜响应")
public class AssetReceiveSelectResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("领用单id")
    private Long receiveOrderId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("领用人id")
    private Long receiveUserId;

    @ApiModelProperty("领用人")
    private String receiveUserName;

    @ApiModelProperty("领用人部门名称")
    private String receiveDeptName;

    @ApiModelProperty("领用日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("预计归还日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectReturnDate;

    @ApiModelProperty("使用人")
    private String useUserName;

    @ApiModelProperty("归还状态 0未归还 1部分归还 2全部归还")
    private Integer returnStatus;

    @ApiModelProperty("未归还件数（Σ明细 receive_num−returned_num）")
    private Integer unreturnedNum;
}
