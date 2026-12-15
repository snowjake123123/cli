package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquirySheetPageRespVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPricePageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 采购询价单主表及其分页候选查询。
 *
 * @author kimi0614
 * @since 2026-11-30
 */
@Mapper
public interface InqPurInquirySheetMapper extends JhBaseMapper<InqPurInquirySheet> {
    Page<InqPurInquirySheetPageRespVo> pageQuery(@Param("query") InqPurInquirySheetQueryVo queryVO,
                                                 Page<InqPurInquirySheetPageRespVo> inqPurInquirySheetRespVOPage);

    InqPurInquirySheet getDetailById(@Param("id") Long id,
                                     @Param("userId") Long userId);

    Page<SysUserListVo> funnelPreparedBy(@Param("query") InqPurInquirySheetQueryVo queryVO,
                                         Page<SysUserListVo> page);

    /**
     * 按已鉴权用户范围分页查询手动新增单制单人候选。
     *
     * @param userIds        当前用户及其递归下级
     * @param orgId          当前组织
     * @param currentUserId  当前用户，用于将本人置顶
     * @param funnelKeyword  姓名、工号或用户编号模糊关键字
     * @param page           数据库分页参数
     * @return 可选制单人分页
     */
    Page<SysUserListVo> personalPreparedByCandidates(@Param("userIds") List<Long> userIds,
                                                     @Param("orgId") Long orgId,
                                                     @Param("currentUserId") Long currentUserId,
                                                     @Param("funnelKeyword") String funnelKeyword,
                                                     Page<SysUserListVo> page);

    Page<SysUserListVo> funnelParticipants(@Param("query") InqPurInquirySheetQueryVo queryVO,
                                           Page<SysUserListVo> page);

    Page<SysUserListVo> funnelSaleInquirers(@Param("query") InqPurInquirySheetQueryVo queryVO,
                                            Page<SysUserListVo> page);

    /**
     * 历史价查询（采购询价单+采购订单）- 分页
     *
     * @param page  分页模型
     * @param reqVo 条件对象
     * @return 历史价列表
     */
    Page<InquiryProductHistoricalPricePageVo> queryHistoricalPrice(Page<InquiryProductHistoricalPricePageVo> page,
                                                                   @Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    /**
     * 历史价查询（采购询价单+采购订单）- 全部
     *
     * @param reqVo 条件对象
     * @return 历史价列表
     */
    List<InquiryProductHistoricalPricePageVo> queryHistoricalPrice(@Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    /**
     * 历史价-制单人漏斗
     *
     * @param page  分页模型
     * @param reqVo 条件对象
     * @return 制单人分页列表
     */
    Page<SysUserListVo> funnelHistoricalPrepared(Page<SysUserListVo> page, @Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    Page<SysUserListVo> funnelResponsible(@Param("query") InqPurInquirySheetQueryVo queryVO,
                                          Page<SysUserListVo> page);

    List<InqSaleInquiryProductSpu> quotaPdByPurIds(@Param("ids") List<Long> ids,
                                                   @Param("userId") Long userId);

    @MapKey("pur_inquiry_id")
    Map<Long, Map<String, Object>> adoptedCountMap(@Param("ids") List<Long> ids);
    boolean isPanoramaPermission(@Param("query") BizOrderPermissionVo permissionVo);
}
