package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrRecordActivity;
import com.huake.erp.co.vo.resp.report.CoWrActivityRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-报告动态 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRecordActivityMapper extends BaseMapper<CoWrRecordActivity> {

    /**
     * 查询报告动态时间线
     *
     * @param recordId  报告ID
     * @param versionId 版本ID（可为空）
     * @return 动态展示数据
     */
    List<CoWrActivityRespVo> selectTimeline(@Param("recordId") Long recordId, @Param("versionId") Long versionId);

    /**
     * 统计同一操作人同一幂等令牌的动态数量
     *
     * @param recordId    报告ID
     * @param versionId   版本ID
     * @param operatorId  操作人ID
     * @param clientToken 客户端幂等令牌
     * @return 数量
     */
    Long countByToken(@Param("recordId") Long recordId, @Param("versionId") Long versionId,
                      @Param("operatorId") Long operatorId, @Param("clientToken") String clientToken);
}
