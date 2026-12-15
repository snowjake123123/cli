package com.huake.erp.fms.customsgoods.vo.req;

import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货物报关单-单证原件导入（免勾选）请求。
 *
 * <p>与批量/单一导入（{@link FmsTaxRefundCustomsGoodsImportReqVo}，Excel 数据 + 可选原件整体导入）
 * 入参不同构：原件导入只带原件文件与匹配范围，故单独建 VO。</p>
 *
 * <p>匹配范围规则（selectedIds）：传入列表勾选的票 ID 集合时，仅在范围内匹配；
 * 为空（列表未勾选/全量模式）时匹配当前组织下全部货物报关单。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-10
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsOriginalImportReqVo", description = "货物报关单-单证原件导入请求")
public class FmsTaxRefundCustomsGoodsOriginalImportReqVo {

    @ApiModelProperty(value = "匹配范围：货物报关单列表勾选的票 ID 集合；为空=匹配当前组织下全部货物报关单")
    private List<Long> selectedIds;

    @ApiModelProperty(value = "单证原件文件列表（SysFile 引用，≤200 个可含 1 个 zip）")
    private List<SysFile> originalFiles;

}
