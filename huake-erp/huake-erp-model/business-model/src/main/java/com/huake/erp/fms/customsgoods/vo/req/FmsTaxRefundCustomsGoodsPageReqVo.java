package com.huake.erp.fms.customsgoods.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 货物报关单分页查询参数。
 *
 * <p>漏斗筛选项为独立字段（对齐 FmsInputInvoiceQueryVo 先例），<b>-99 代表空值</b>：
 * 文本列为 NULL 或空串；币别为未匹配基础资料置空（currency_id IS NULL）。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FmsTaxRefundCustomsGoodsPageReqVo extends PageVO {

    @ApiModelProperty("关键字，对报关单号、合同协议号、境外收发货人模糊匹配，OR 关系")
    private String keyword;

    @ApiModelProperty("日期类型：exportDate-出口日期（默认），declareDate-申报日期")
    private String dateType = "exportDate";

    @ApiModelProperty("筛选开始日期，按 dateType 解释")
    private Date dateStart;

    @ApiModelProperty("筛选结束日期，按 dateType 解释")
    private Date dateEnd;

    @ApiModelProperty("运输方式筛选项（静态漏斗），-99 代表空")
    private List<String> transportModes;

    @ApiModelProperty("监管方式筛选项（静态漏斗），-99 代表空")
    private List<String> superviseModes;

    @ApiModelProperty("报关状态筛选项（静态漏斗），-99 代表空")
    private List<String> customsStatuses;

    @ApiModelProperty("进出口标志筛选项，-99 代表空")
    private List<String> ieFlags;

    @ApiModelProperty("成交方式筛选项（动态漏斗），-99 代表空")
    private List<String> dealModes;

    @ApiModelProperty("贸易国筛选项（动态漏斗），-99 代表空")
    private List<String> tradeCountries;

    @ApiModelProperty("申报单位筛选项（动态漏斗），-99 代表空")
    private List<String> declareUnits;

    @ApiModelProperty("境内收发货人筛选项（动态漏斗），-99 代表空")
    private List<String> operateUnits;

    @ApiModelProperty("境外收发货人筛选项（动态漏斗），-99 代表空")
    private List<String> overseasConsignors;

    @ApiModelProperty("币别筛选项（动态漏斗，传币别基础资料ID，来自 /funnelCurrency 选项 id），-99 代表空（未匹配置空）；"
            + "Long 类型保证与 BIGINT 列整型精确比较（字符串比较会按 DOUBLE 丢失 19 位 ID 精度）")
    private List<Long> currencyIds;

    @ApiModelProperty("单证原件漏斗（可多选，OR 关系）：UPLOADED-已上传、NONE-未上传；不传=全部（ALL）")
    private List<String> originalFilters;

    @ApiModelProperty("主键集合（导出所选用）：非空时仅查询这些票；不传=不限制")
    private List<Long> ids;
}
