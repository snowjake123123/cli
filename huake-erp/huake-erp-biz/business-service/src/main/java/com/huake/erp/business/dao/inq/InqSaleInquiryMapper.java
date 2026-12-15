package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPageReqVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 销售询价表 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Mapper
public interface InqSaleInquiryMapper extends BaseMapper<InqSaleInquiry> {

    /**
     * 分页数据查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 分页数据
     */
    Page<InqSaleInquiryPageRespVo> page(@Param("page") Page<InqSaleInquiryPageRespVo> page, @Param("reqVo") InqSaleInquiryPageReqVo reqVo);

    /**
     * 询询价人漏斗
     *
     * @param page  分页参数
     * @param reqVo 询询价人参数
     * @return 询询价人漏斗
     */
    Page<SysUser> funnelPrepared(@Param("page") Page<SysUser> page, @Param("reqVo") InqSaleInquiryPageReqVo reqVo);

    /**
     * 参与人漏斗
     *
     * @param page  分页参数
     * @param reqVo 询询价人参数
     * @return 询询价人漏斗
     */
    Page<SysUser> funnelParticipant(@Param("page") Page<SysUser> page, @Param("reqVo") InqSaleInquiryPageReqVo reqVo);

    /**
     * 创建人漏斗
     *
     * @param page  分页参数
     * @param reqVo 询询价人参数
     * @return 询询价人漏斗
     */
    Page<SysUser> funnelCreator(@Param("page") Page<SysUser> page, @Param("reqVo") InqSaleInquiryPageReqVo reqVo);

    /**
     * 根据id查询询价单
     *
     * @param inquiryId 询价单id
     * @return 询价单
     */
    InqSaleInquiry getById(@Param("inquiryId") Long inquiryId);

    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

}
