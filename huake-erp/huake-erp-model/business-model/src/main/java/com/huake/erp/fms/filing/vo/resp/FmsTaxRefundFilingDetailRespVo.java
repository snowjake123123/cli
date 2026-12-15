package com.huake.erp.fms.filing.vo.resp;

import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsDetailRespVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 退税备案库详情抽屉响应——备案库模块<b>自有类型</b>,与货物报关单详情 VO（FmsTaxRefundCustomsGoodsDetailRespVo）
 * 分离,接口契约互不借用（避免"备案库接口返回货物报关单 VO"的语义歧义）。
 *
 * <p>两种形态,由 detailSource 区分,前端据此切换抽屉渲染:</p>
 * <ul>
 *   <li>detailSource=1 货物报关单详情:票在货物报关单模块有数据,三区 + 单证原件由货物报关单详情
 *       同名转换而来(字段与货物报关单详情完全一致);</li>
 *   <li>detailSource=2 退税申报详情:票仅有退税申报来源,按申报批次+申报明细降级组装——
 *       基本信息区仅填报关单号/出口日期/申报日期,商品信息区为申报明细口径
 *       (项号/HS编码/商品名称/出口数量/计量单位/币制),集装箱与单证原件为空。</li>
 * </ul>
 *
 * <p>三区内部类以空继承复用货物报关单详情的字段定义(同名字段一一对应,零重复维护):
 * 字段演进跟随货物报关单详情;转换用 BeanUtil 按同名字段拷贝。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-11
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundFilingDetailRespVo", description = "退税备案库详情抽屉响应")
public class FmsTaxRefundFilingDetailRespVo {

    @ApiModelProperty("详情数据来源：1货物报关单详情；2退税申报单详情（票无货物报关单时按申报降级组装），前端据此切换抽屉渲染")
    private Integer detailSource;

    @ApiModelProperty("基本信息区（detailSource=1：表 4-3 全部字段；=2：仅报关单号/出口日期/申报日期）")
    private BasicInfo basic;

    @ApiModelProperty("商品信息区（detailSource=1：表 4-4 全部字段按项号升序；=2：申报明细口径按行号升序）")
    private List<GoodsItem> items;

    @ApiModelProperty("集装箱信息区（仅 detailSource=1 有值,申报侧无此数据）")
    private List<ContainerInfo> containers;

    @ApiModelProperty("单证原件附件列表（仅 detailSource=1 有值;系统统一业务文件结构 BizFileResp）")
    private List<BizFileResp> originals;

    /**
     * 基本信息区(字段定义复用货物报关单详情 BasicInfo,空继承)。
     */
    @Getter
    @Setter
    public static class BasicInfo extends FmsTaxRefundCustomsGoodsDetailRespVo.BasicInfo {
    }

    /**
     * 商品信息区(字段定义复用货物报关单详情 GoodsItem,空继承)。
     */
    @Getter
    @Setter
    public static class GoodsItem extends FmsTaxRefundCustomsGoodsDetailRespVo.GoodsItem {
    }

    /**
     * 集装箱信息区(字段定义复用货物报关单详情 ContainerInfo,空继承)。
     */
    @Getter
    @Setter
    public static class ContainerInfo extends FmsTaxRefundCustomsGoodsDetailRespVo.ContainerInfo {
    }
}
