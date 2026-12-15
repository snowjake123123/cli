package com.huake.erp.fms.customsgoods.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 货物报关单漏斗选项查询参数（6 个动态漏斗接口共用，漏斗字段由接口 URL 决定：
 * 币别/成交方式/贸易国/申报单位/境内收发货人/境外收发货人）。
 *
 * <p>继承列表分页参数——筛选条件（keyword/日期/原件状态/各漏斗筛选项）与列表完全同构，
 * 漏斗选项为“当前筛选结果”去重分页（对齐 FmsInputInvoiceQueryVo 列表与漏斗共用查询参数的先例）；
 * 当前漏斗自身的筛选项不参与本漏斗选项查询（勾选不收窄本漏斗选项列表），由 service 入口置空。</p>
 *
 * <p>funnelKeyword / funnelSorts 遵循项目漏斗通用约定：</p>
 * <ul>
 *   <li>funnelKeyword（本 VO 定义，同 KeywordVo 语义）：对当前漏斗字段本身模糊匹配，
 *       用于选项搜索框过滤（空值选项不参与匹配）；</li>
 *   <li>funnelSorts（继承 PageVO）：漏斗已勾选的选项值集合（-99 代表空值选项），
 *       SQL 层置顶后分页。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FmsTaxRefundCustomsGoodsFunnelReqVo extends FmsTaxRefundCustomsGoodsPageReqVo {

    @ApiModelProperty("漏斗关键字：对当前漏斗字段本身模糊匹配（选项搜索框过滤）")
    private String funnelKeyword;
}
