package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrRecordRecipient;
import com.huake.erp.co.vo.resp.report.CoWrRecipientRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-报告收件人 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRecordRecipientMapper extends BaseMapper<CoWrRecordRecipient> {

    /**
     * 按版本ID查询收件人展示数据
     *
     * @param versionId 版本ID
     * @return 收件人展示数据
     */
    List<CoWrRecipientRespVo> selectRespByVersionId(@Param("versionId") Long versionId);

    /**
     * 按版本ID查询收件人实体
     *
     * @param versionId 版本ID
     * @return 收件人集合
     */
    List<CoWrRecordRecipient> selectByVersionId(@Param("versionId") Long versionId);

    /**
     * CAS 更新审阅标记（仅当 review_flag=0 时更新）
     *
     * @param recipientId      收件人ID
     * @param reviewActivityId 审阅动态ID
     * @return 影响行数
     */
    int updateReviewFlag(@Param("recipientId") Long recipientId, @Param("reviewActivityId") Long reviewActivityId);

    /**
     * CAS 更新已读标记（仅当 read_flag=0 时更新）
     *
     * @param recipientId 收件人ID
     * @return 影响行数
     */
    int updateReadFlag(@Param("recipientId") Long recipientId);
}
