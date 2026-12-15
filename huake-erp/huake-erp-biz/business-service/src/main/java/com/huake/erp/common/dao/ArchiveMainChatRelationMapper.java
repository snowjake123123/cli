package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.ArchiveMainChatListVo;
import com.huake.erp.common.entity.ArchiveMainChatRelation;
import com.huake.erp.common.entity.ArchiveMainChatSearchVo;
import com.huake.erp.common.entity.DailyMessageStatDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface ArchiveMainChatRelationMapper extends BaseMapper<ArchiveMainChatRelation> {

    // 分页查询列表
    @InterceptorIgnore(tenantLine = "true")
    Page<ArchiveMainChatListVo> selectPageList(Page<ArchiveMainChatListVo> page, @Param("searchVo") ArchiveMainChatSearchVo searchVo);

    // 不分页查询列表
    @InterceptorIgnore(tenantLine = "true")
    List<ArchiveMainChatListVo> selectListNoPage(@Param("searchVo") ArchiveMainChatSearchVo searchVo);

    @InterceptorIgnore(tenantLine = "true")
    List<ArchiveMainChatRelation> selectListNoPageNoTenant(@Param("searchVo") ArchiveMainChatSearchVo searchVo);

    // 批量插入数据
    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("list") List<ArchiveMainChatRelation> list);

    // 删除当天已同步数据（避免重复）
    @InterceptorIgnore(tenantLine = "true")
    int deleteTodayData(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    /**
     * 统计主表数据对应的当日（create_time）消息数/最后消息
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @return 统计结果
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DailyMessageStatDTO> statDailyMessageByMainData(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<DailyMessageStatDTO> statDailyMessageBySerializedAndAccountId(
            @Param("paramList") List<Map<String, Object>> paramList,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId
    );

    /**
     * 批量更新主表的消息数/最后消息/最后消息时间
     *
     * @param statList 统计结果列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateDailyMessageStat(@Param("statList") List<DailyMessageStatDTO> statList);

    /**
     * 统计指定会话+账号在时间范围内的消息数
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer countMessageBySerializedAndAccountId(
            @Param("serialized") String serialized,
            @Param("accountId") Long accountId,
            @Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId
    );

    /**
     * 批量删除主表记录
     */
    @InterceptorIgnore(tenantLine = "true")
    void batchDeleteByIds(@Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    LocalDate selectLastArchiveDateByChatContactId(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId, @Param("chatContactId") Long chatContactId);

    /**
     * 根据用户ID、租户ID、组织ID查询分管的账号ID列表
     *
     * @param chargeUserId 分管人ID
     * @param tenantId     租户ID
     * @param orgId        组织ID
     * @return 账号ID列表
     */
    List<Long> selectAccountIdByUser(
            @Param("chargeUserId") Long chargeUserId,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId
    );

    /**
     * 根据账号ID列表查询对应的number列表
     *
     * @param accountIds 账号ID列表
     * @return 电话号码列表
     */
    List<String> selectNumberByAccountIds(@Param("accountIds") List<Long> accountIds);

    /**
     * 跟进记录迁移：更新沟通记录的关联主体和联系人
     */
    int updateForMigration(@Param("targetBillId") Long targetBillId,
                           @Param("targetContactId") Long targetContactId,
                           @Param("sourceBillId") Long sourceBillId,
                           @Param("sourceContactId") Long sourceContactId,
                           @Param("billType") Integer billType,
                           @Param("startTime") java.util.Date startTime,
                           @Param("endTime") java.util.Date endTime);

    /**
     * 跟进记录迁移：统计符合条件的沟通记录预计数量（非精确值）
     */
    @InterceptorIgnore(tenantLine = "true")
    int countForMigration(@Param("sourceBillId") Long sourceBillId,
                          @Param("sourceContactId") Long sourceContactId,
                          @Param("billType") Integer billType,
                          @Param("startTime") java.util.Date startTime,
                          @Param("endTime") java.util.Date endTime);
}
