package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpContactRecord;
import com.huake.erp.bp.vo.req.BpFollowUpRecordReqVo;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Mapper
public interface BpContactRecordMapper extends BaseMapper<BpContactRecord> {

    /**
     * 查询联系记录列表
     *
     * @param page  分页模型
     * @param reqVo 查询条件实体类
     * @return 联系记录列表
     */
    Page<BpFollowUpRecordRespVo> findList(Page<BpFollowUpRecordRespVo> page,
                                          @Param("reqVo") BpFollowUpRecordReqVo reqVo);

    /**
     * 跟进记录迁移：更新BP联系记录的关联对象和联系人
     */
    int updateForMigration(@Param("targetObjId") Long targetObjId,
                           @Param("targetContactId") Long targetContactId,
                           @Param("sourceObjId") Long sourceObjId,
                           @Param("sourceContactId") Long sourceContactId,
                           @Param("objType") Integer objType,
                           @Param("startTime") java.util.Date startTime,
                           @Param("endTime") java.util.Date endTime);

    /**
     * 跟进记录迁移：统计符合条件的 BP 联系记录预计数量（非精确值）
     */
    @InterceptorIgnore(tenantLine = "true")
    int countForMigration(@Param("sourceObjId") Long sourceObjId,
                          @Param("sourceContactId") Long sourceContactId,
                          @Param("objType") Integer objType,
                          @Param("startTime") java.util.Date startTime,
                          @Param("endTime") java.util.Date endTime);
}
