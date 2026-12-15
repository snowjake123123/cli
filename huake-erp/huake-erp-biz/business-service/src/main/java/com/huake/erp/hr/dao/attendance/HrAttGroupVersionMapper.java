package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 不可变组版本日期选版、身份复核及管理保存锁。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Mapper
public interface HrAttGroupVersionMapper extends BaseMapper<HrAttGroupVersion> {

    /**
     * 读取组织在目标日各未删除组的适用快照，供归属回落及无绑定配置解析。
     *
     * @param orgId        组织ID
     * @param businessDate 业务日期
     * @return 每组一条适用快照
     */
    List<HrAttGroupVersion> selectApplicableForOrg(@Param("orgId") Long orgId,
                                                   @Param("businessDate") LocalDate businessDate);


    /**
     * 按人员日已冻结的版本ID读取快照，不重新校验版本生效日期。
     * 历史申请补建允许引用补建时有效的较晚版本，日期选版另用selectApplicable系列方法。
     *
     * @param orgId  组织ID
     * @param id     已冻结的组版本ID
     * @param locked 是否保护快照到提交
     * @return 组织内未删除的冻结版本，不存在时为空
     */
    HrAttGroupVersion selectIdentity(@Param("orgId") Long orgId, @Param("id") Long id,
                                     @Param("locked") boolean locked);

    /**
     * 批量读取人员日已冻结版本，不按业务日期再次筛选，也不替换为当前版本。
     *
     * @param orgId 组织ID
     * @param ids   非空冻结版本ID集合
     * @return 组织内未删除的冻结版本
     */
    List<HrAttGroupVersion> selectIdentities(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    /**
     * 锁住组织身份行，覆盖组织尚无考勤组时的并发创建。
     *
     * @param orgId 可信组织ID
     * @return 已锁定的组织ID
     */
    Long lockOrganization(@Param("orgId") Long orgId);

    /**
     * 按稳定组ID顺序锁定主档，保护快照输入和组内修订分配。
     *
     * @param orgId    组织ID
     * @return 已锁定主档的ID和当前保存CAS
     */
    List<HrAttGroup> lockGroups(@Param("orgId") Long orgId);


    /**
     * 查询各稳定组的最大生效修订号，用于追加不可变版本时分配新修订。
     *
     * @param orgId    组织ID
     * @param groupIds 非空的稳定组ID集合
     * @return 每组一条，仅含 group_id 与 group_version_no
     */
    List<HrAttGroupVersion> selectMaxVersionNoByGroups(@Param("orgId") Long orgId,
                                                       @Param("groupIds") List<Long> groupIds);

    /**
     * 按生效业务日查询该日各次保存的未取消版本。
     *
     * @param orgId        组织ID
     * @param groupIds     非空稳定组ID集合
     * @param businessDate 生效业务日
     * @return 该生效业务日已存在的快照行，无行不返回
     */
    List<HrAttGroupVersion> selectByEffectiveDate(@Param("orgId") Long orgId, @Param("groupIds") List<Long> groupIds,
                                                  @Param("businessDate") LocalDate businessDate);

    /**
     * 按业务日选择各组适用的生效快照。
     *
     * <p>只取 {@code effective_business_date <= 目标业务日} 且该日修订最高的一行，
     * 不用全局最大修订替代日期条件。</p>
     *
     * @param orgId        组织ID
     * @param groupIds     非空稳定组ID集合
     * @param businessDate 目标业务日零点
     * @return 各组适用版本，缺失组不返回
     */
    List<HrAttGroupVersion> selectApplicable(@Param("orgId") Long orgId, @Param("groupIds") List<Long> groupIds,
                                             @Param("businessDate") LocalDate businessDate);

    /**
     * 管理端选择各组含未来安排的最新配置。
     *
     * @param orgId 组织ID
     * @return 每组唯一管理版本
     */
    List<HrAttGroupVersion> selectLatestForOrg(@Param("orgId") Long orgId);

    /**
     * 员工锁内核对适用版本与固定人员用途。
     *
     * @param orgId        组织ID
     * @param userId       用户ID
     * @param businessDate 业务日期
     * @return 本人命中的适用版本
     */
    List<HrAttGroupVersion> selectApplicableForUser(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                                    @Param("businessDate") LocalDate businessDate);

    /**
     * 核对消息版本在消息业务日的组内适用性，删除主档不抹历史。
     *
     * @param orgId        组织ID
     * @param id           消息版本ID
     * @param businessDate 消息业务日期
     * @return 仍适用的版本
     */
    HrAttGroupVersion selectApplicableIdentity(@Param("orgId") Long orgId, @Param("id") Long id,
                                               @Param("businessDate") LocalDate businessDate);
}
