package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 归还单明细放大镜响应：关联领用单口径下，只回该单「未归还」（{@code returned_num < receive_num}）的领用明细
 * <p>
 * 行主键即 {@code receiveDetailId}，前端选行后回填到归还明细入参，归还数量与资产快照由服务端按领用明细取，
 * 不接受前端传值，防止把已还完的行再还一次。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnableDetailResp", description = "归还单可还资产放大镜响应")
public class AssetReturnableDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("领用明细id（归还明细回写 returned_num 的锚点）")
    private Long receiveDetailId;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("存放地点（领用明细快照，归还位置默认值）")
    private String location;

    @ApiModelProperty("首个末级分类id（取资产档案挂载分类的首个末级，供归还明细带出，无末级分类时为空）")
    private Long firstCategoryId;

    @ApiModelProperty("首个末级分类名称（只显示该分类自身，不拼父级路径）")
    private String firstCategoryName;

    @ApiModelProperty("领用数量")
    private Integer receiveNum;

    @ApiModelProperty("累计已归还数量")
    private Integer returnedNum;

    @ApiModelProperty("未归还数量=领用数量−已归还数量")
    private Integer unreturnedNum;
}
