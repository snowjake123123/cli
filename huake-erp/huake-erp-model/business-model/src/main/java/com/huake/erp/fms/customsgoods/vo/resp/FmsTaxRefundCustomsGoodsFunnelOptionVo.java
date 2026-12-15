package com.huake.erp.fms.customsgoods.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 货物报关单漏斗选项（key/value 结构,对齐电子报关单漏斗先例 CustomsDeclarationTradeModeVo）：
 * <ul>
 *   <li>字典类漏斗（监管方式/运输方式/成交方式）：id = 库内存储值（标准 code,存量兼容期可能是中文简称）,
 *       value = 海关字典的当前语言展示名——前端勾选后回传 id,列表筛选按库内原值精确匹配;</li>
 *   <li>自由文本漏斗（贸易国/申报单位/境内收发货人/境外收发货人）：id = value = 库内原值;</li>
 *   <li>空选项的 id 为 "-99"，value 为 null。</li>
 * </ul>
 * 币别漏斗除外（DownListVo：id=币别基础资料 Long ID,历史结构不变）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-11
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsFunnelOptionVo", description = "货物报关单漏斗选项")
public class FmsTaxRefundCustomsGoodsFunnelOptionVo {

    @ApiModelProperty("选项标识 = 库内存储值（字典类为标准 code,自由文本类为原文;-99 为空选项),筛选回传用")
    private String id;

    @ApiModelProperty("选项展示名，空选项为 null（字典类为当前语言名称，未命中或自由文本类为原值）")
    private String value;
}
