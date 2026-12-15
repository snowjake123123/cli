package com.huake.erp.ad.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.ad.entity.BizAdConsumption;
import com.huake.erp.ad.vo.resp.AdAmortizedMonthVo;
import com.huake.erp.ad.vo.resp.AdCountMonthVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

/**
 * 广告消费台账Mapper
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Mapper
public interface BizAdConsumptionMapper extends BaseMapper<BizAdConsumption> {

    /**
     * 按渠道+店铺+年份查询各月均摊消耗（从广告台账 marketing_ad_ledger 汇总）
     * 渠道现以 channelName 关联 marketing_ad_apply.channel_name
     */
    List<AdAmortizedMonthVo> listAmortizedByMonth(@Param("channelName") String channelName,
                                                   @Param("shopAccountId") String shopAccountId,
                                                   @Param("statYear") Integer statYear,
                                                   @Param("orgId") Long orgId);

    /**
     * 年度累计均摊消耗（精确口径，用于卡片「累计消耗总额」）。
     * <p>对每个 once 资源按「月摊未取整 × 本年覆盖自然月数」求和后再 ROUND(2)，
     * 避免 {@link #listAmortizedByMonth} 逐月先 ROUND 再累加放大舍入误差（如 46.67×6=280.02 vs 单笔成本 280.00）。</p>
     *
     * @param channelName   渠道名称（为空时汇总全部渠道）
     * @param shopAccountId 店铺账号ID（为空时不按店铺过滤）
     * @param statYear      统计年份
     * @return 年度累计均摊消耗
     */
    BigDecimal sumAmortizedForYear(@Param("channelName") String channelName,
                                   @Param("shopAccountId") String shopAccountId,
                                   @Param("statYear") Integer statYear,
                                   @Param("orgId") Long orgId);

    /**
     * 批量逻辑删除（组织隔离：仅删除当前登录组织的数据）
     */
    int deleteByIds(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 按唯一键（渠道+店铺+年份+月份）查询消费台账记录，含已逻辑删除的记录。
     * <p>消费台账删除为逻辑删除（delete_flag=1），数据仍占用唯一索引
     * {@code uk_ten_channel_shop_year_month}；若 MP 自动过滤逻辑删除则查不到已删记录，
     * 重新新增会撞唯一索引报「单据业务字段重复」。故此处手动控制 delete_flag IN (0,1)，
     * 供新增/导入时复用已删除记录并复位，避免唯一索引冲突。</p>
     */
    BizAdConsumption selectByUniqueKey(@Param("channelName") String channelName,
                                       @Param("shopAccountId") String shopAccountId,
                                       @Param("statYear") Integer statYear,
                                       @Param("statMonth") Integer statMonth,
                                       @Param("orgId") Long orgId);

    /**
     * 复位逻辑删除标记（delete_flag=0），用于「删除后重新新增」时复用已逻辑删除的记录。
     * <p>delete_flag 在 BaseModel 上标注了 {@code @TableLogic}，MyBatis-Plus 会在 update/updateById 的
     * WHERE 上自动追加 {@code delete_flag=0}，导致对已删除记录(delete_flag=1)的更新匹配 0 行而失效。
     * 因此这里用原生 {@code @Update} 绕过 MP 的逻辑删除注入，直接复位。</p>
     *
     * @param consumptionId 记录ID
     * @return 影响行数
     */
    @Update("UPDATE marketing_ad_consumption SET delete_flag = 0 WHERE consumption_id = #{consumptionId} AND org_id = #{orgId}")
    int reactivateById(@Param("consumptionId") Long consumptionId, @Param("orgId") Long orgId);

    /**
     * 查询某渠道某年某月的均摊消耗合计。
     * 口径：marketing_ad_material 中 resource_status IN (执行中=1, 已完成=2)、cost_type='once'(一次性充值)，
     * 且在指定年-月处于执行/完成周期内的资源，其实际月度均摊(actualMonthlyAmort)之和。
     * 渠道现以 channelName 关联 marketing_ad_apply.channel_name
     */
    BigDecimal sumAmortizedForMonth(@Param("channelName") String channelName,
                                    @Param("shopAccountId") String shopAccountId,
                                    @Param("statYear") Integer statYear,
                                    @Param("statMonth") Integer statMonth,
                                    @Param("orgId") Long orgId);

    /**
     * 根据渠道名称+店铺ID反查来源方式（marketing_ad_channel_shop.source_way）
     * 消费台账的 shopAccountId 存的是 marketing_ad_channel_shop.shop_id
     */
    String getSourceWay(@Param("channelName") String channelName,
                        @Param("shopAccountId") String shopAccountId,
                        @Param("orgId") Long orgId);

    /**
     * 按月统计新增线索数
     * 口径：bo_clue_base 中公海私海线索(clue_type IN (1,2))，来源为指定渠道（source_name=渠道名+source_type=来源方式），
     *       创建时间在指定年份内，按月分组计数
     */
    List<AdCountMonthVo> countLeadsByMonth(@Param("channelName") String channelName,
                                           @Param("sourceWay") String sourceWay,
                                           @Param("statYear") Integer statYear,
                                           @Param("orgId") Long orgId);

    /**
     * 按月统计新增客户数
     * 口径：crm_customer_base 中公海私海客户(customer_status IN (0,1))，排除回收站(recycle_type=0)和黑名单(customer_status!=3)，
     *       客户来源为指定渠道（customer_source_name=渠道名+customer_source_type=来源方式），创建时间在指定年份内，按月分组计数
     */
    List<AdCountMonthVo> countCustomersByMonth(@Param("channelName") String channelName,
                                               @Param("sourceWay") String sourceWay,
                                               @Param("statYear") Integer statYear,
                                               @Param("orgId") Long orgId);

    /**
     * 按月统计新增联系人数
     * 口径：sys_contact 中归属于公海私海客户(非回收站/非黑名单)的联系人，客户来源为指定渠道，联系人创建时间在指定年份内，按月分组计数
     */
    List<AdCountMonthVo> countContactsByMonth(@Param("channelName") String channelName,
                                              @Param("sourceWay") String sourceWay,
                                              @Param("statYear") Integer statYear,
                                              @Param("orgId") Long orgId);
}
