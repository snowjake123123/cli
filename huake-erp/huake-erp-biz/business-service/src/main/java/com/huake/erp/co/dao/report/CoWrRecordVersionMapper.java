package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-报告提交版本 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRecordVersionMapper extends BaseMapper<CoWrRecordVersion> {

    /**
     * 查询报告最新版本
     *
     * @param recordId 报告ID
     * @return 最新版本
     */
    CoWrRecordVersion selectLatest(@Param("recordId") Long recordId);

    /**
     * 查询报告全部版本（按版本号倒序）
     *
     * @param recordId 报告ID
     * @return 版本集合
     */
    List<CoWrRecordVersion> selectByRecordId(@Param("recordId") Long recordId);

    /**
     * 物理删除报告的草稿工作副本（version_no = 0）
     * <p>
     * 草稿副本会被反复重建，逻辑删除会与唯一键 uk_version(record_id, version_no, delete_flag) 冲突，
     * 故此处按物理删除处理。
     *
     * @param recordId 报告ID
     * @return 影响行数
     */
    int deleteDraftCopy(@Param("recordId") Long recordId);
}
