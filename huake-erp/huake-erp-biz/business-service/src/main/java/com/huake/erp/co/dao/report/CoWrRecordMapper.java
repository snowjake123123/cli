package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.vo.req.report.CoWrRecordPageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordAttachmentRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordPageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrStatusCountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-报告主表 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRecordMapper extends BaseMapper<CoWrRecord> {

    /**
     * 报告列表分页查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 报告分页结果
     */
    Page<CoWrRecordPageRespVo> page(Page<CoWrRecordPageRespVo> page, @Param("reqVo") CoWrRecordPageReqVo reqVo);

    /**
     * 报告列表动态漏斗查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    Page<CoWrFunnelItemVo> funnel(Page<CoWrFunnelItemVo> page, @Param("reqVo") CoWrRecordPageReqVo reqVo);

    /**
     * 按列表筛选条件查询记录ID序列（详情上一条/下一条）
     *
     * @param reqVo 查询参数
     * @return 记录ID列表（按列表排序）
     */
    List<Long> selectIdsByQuery(@Param("reqVo") CoWrRecordPageReqVo reqVo);

    /**
     * 查询业务对象关联的文件（含创建人与创建时间）
     *
     * @param objId   业务ID
     * @param objType 业务类型
     * @return 附件列表
     */
    List<CoWrRecordAttachmentRespVo> selectRelatedAttachments(@Param("objId") Long objId,
                                                              @Param("objType") Integer objType);

    /**
     * 按汇报人 + 报告类型 + 周期开始时间查询唯一报告
     *
     * @param orgId       组织ID
     * @param reporterId  汇报人ID
     * @param reportType  报告类型
     * @param periodStart 周期开始时间
     * @return 报告主表
     */
    CoWrRecord selectByUnique(@Param("orgId") Long orgId, @Param("reporterId") Long reporterId,
                              @Param("reportType") Integer reportType, @Param("periodStart") Date periodStart);

    /**
     * 统计模板下被引用的报告数量（含草稿、已提交、已审阅、已归档）
     *
     * @param templateId 模板ID
     * @return 数量
     */
    Long countReferencedByTemplate(@Param("templateId") Long templateId);

    /**
     * 物理清理同唯一键的历史已删除记录，避免逻辑删除时 uk_record 冲突
     *
     * @param tenantId    租户ID
     * @param orgId       组织ID
     * @param reporterId  汇报人ID
     * @param reportType  报告类型
     * @param periodStart 周期开始时间
     * @return 删除数量
     */
    int physicalDeleteDeletedDuplicates(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                        @Param("reporterId") Long reporterId, @Param("reportType") Integer reportType,
                                        @Param("periodStart") Date periodStart);

    /**
     * 按汇报人统计各状态报告数量（与列表同口径：日期范围 / 关键字 / 报告类型）
     *
     * @param reqVo 查询参数（orgId、currentUserId 由 Service 装配）
     * @return 状态数量集合
     */
    List<CoWrStatusCountVo> countByReporterStatus(@Param("reqVo") CoWrRecordPageReqVo reqVo);

    /**
     * 按团队数据权限统计各状态报告数量（与列表同口径：日期范围 / 关键字 / 报告类型）
     *
     * @param reqVo 查询参数（orgId、currentUserId、authUserIds 由 Service 装配）
     * @return 状态数量集合
     */
    List<CoWrStatusCountVo> countByTeamStatus(@Param("reqVo") CoWrRecordPageReqVo reqVo);

    /**
     * 统计团队报告待办数量（待我审阅 / 待我阅读）
     *
     * @param reqVo    查询参数（orgId、currentUserId、authUserIds 由 Service 装配）
     * @param todoGroup TO_REVIEW 待我审阅 / TO_READ 待我阅读
     * @return 数量
     */
    Long countTeamTodo(@Param("reqVo") CoWrRecordPageReqVo reqVo, @Param("todoGroup") String todoGroup);

    /**
     * 查询到达自动归档时点的报告候选集
     *
     * @param now 当前时间
     * @return 候选报告集合
     */
    List<CoWrRecord> selectAutoArchiveCandidates(@Param("now") Date now);
}
