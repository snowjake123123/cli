package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionVisitRecord;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitArchiveCandidateRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitPageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 展会拜访记录 Mapper。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Mapper
public interface MarketingExhibitionVisitRecordMapper extends JhBaseMapper<MarketingExhibitionVisitRecord> {

    /**
     * 分页查询拜访记录，并通过创建人执行全局数据权限过滤。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 拜访记录分页
     */
    @DataScope(tableAlias = {"mevr"}, tableColumn = {"create_by"})
    Page<MarketingExhibitionVisitPageRespVo> findPage(Page<MarketingExhibitionVisitPageRespVo> page,
                                                      @Param("reqVo") MarketingExhibitionVisitPageReqVo reqVo);

    /**
     * 按当前页拜访记录 ID 批量查询联系人摘要。
     *
     * @param visitIds 拜访记录 ID 集合
     * @return 联系人摘要
     */
    List<MarketingExhibitionVisitPageRespVo> findContactSnapshotsByVisitIds(@Param("visitIds") List<Long> visitIds);

    /**
     * 按主键查询拜访记录
     *
     * @param reqVo 查询条件
     * @return 拜访记录
     */
    MarketingExhibitionVisitRecord findById(@Param("reqVo") MarketingExhibitionVisitDetailReqVo reqVo);

    /**
     * 按公司名称查询可归档候选。
     *
     * @param companyName 公司名称
     * @param tenantId    租户ID
     * @param orgId       组织ID
     * @param archiveType 档案类型
     * @return 候选档案
     */
    List<MarketingExhibitionVisitArchiveCandidateRespVo> findArchiveCandidates(@Param("companyName") String companyName,
                                                                               @Param("tenantId") Long tenantId,
                                                                               @Param("orgId") Long orgId,
                                                                               @Param("archiveType") Integer archiveType);

    /**
     * 按当前页公司名称批量查询可归档候选。
     *
     * @param companyNames 公司名称集合
     * @param tenantId     租户ID
     * @param orgId        组织ID
     * @return 候选档案
     */
    List<MarketingExhibitionVisitArchiveCandidateRespVo> findArchiveCandidatesByCompanyNames(@Param("companyNames") List<String> companyNames,
                                                                                             @Param("tenantId") Long tenantId,
                                                                                             @Param("orgId") Long orgId);

    /**
     * 查询联系人漏斗，并按拜访记录创建人执行与列表一致的数据权限过滤。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 当前数据权限范围内的联系人分页
     */
    @DataScope(tableAlias = {"mevr"}, tableColumn = {"create_by"})
    Page<UserIdName> contactFunnel(Page<UserIdName> page, @Param("reqVo") MarketingExhibitionVisitPageReqVo reqVo);
}
