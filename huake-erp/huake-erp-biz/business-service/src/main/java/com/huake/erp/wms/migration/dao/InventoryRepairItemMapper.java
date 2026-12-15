package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.MapperProxyMetadata;
import com.baomidou.mybatisplus.core.toolkit.MybatisBatchUtils;
import com.baomidou.mybatisplus.core.toolkit.MybatisUtils;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.model.MigrationCompressedAuditPayload;
import com.huake.erp.wms.migration.support.MigrationAuditPayloadCodec;
import com.huake.erp.wms.vo.resp.InventoryRepairEvidenceChunkRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairModeStatRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReasonStatRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 库存补修任务审计访问；后台批量持久化，查询显式限定认证租户组织。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface InventoryRepairItemMapper extends BaseMapper<InventoryRepairItem> {

    /**
     * 读取对象身份和有界引用信封，旧大证据不传入JVM。
     *
     * @param itemId ERP审计主键
     * @return 对象身份及至多65536字节的每侧引用载荷
     */
    InventoryRepairItem selectEvidenceIndex(@Param("itemId") Long itemId);

    /**
     * 在数据库按原始UTF-8字节切块读取旧本地证据，不在Java中做全文分页。
     *
     * @param itemId 已授权审计主键
     * @param kind 0前像、1后像
     * @param offset UTF-8字节起点
     * @param limit 最多8192字节
     * @return 旧本地证据块及全文摘要
     */
    InventoryRepairEvidenceChunkRespVo selectLocalEvidenceChunk(@Param("itemId") Long itemId, @Param("kind") Integer kind,
                                                               @Param("offset") Long offset, @Param("limit") Integer limit);

    /**
     * 仅公开状态查询时统计全库子任务问题分类，不参与后台高频调度。
     *
     * @param masterId 数据库中已确认的全库主任务ID
     * @return 按模式、类型、阶段、状态及错误码分组的去重对象数
     */
    List<InventoryRepairReasonStatRespVo> selectReasonStats(@Param("masterId") Long masterId);

    /**
     * 统计模式内阻塞和失败对象总数，同对象多问题只累计一次。
     *
     * @param masterId 数据库中已确认的全库主任务ID
     * @return 预检和执行分别统计的去重总数
     */
    List<InventoryRepairModeStatRespVo> selectModeStats(@Param("masterId") Long masterId);

    /**
     * 使用项目批量能力保存远程已提交的对象审计。
     *
     * @param items 同页对象结果
     * @return 是否全部保存成功
     */
    default boolean insertItems(List<InventoryRepairItem> items) {
        return Db.saveBatch(items);
    }

    /**
     * 还原并强校验单行审计参数，调用方仅通过本接口的批量入口写入。
     *
     * @param item   原审计实体，主键继续由MyBatis-Plus分配
     * @param before 原前像的无损传输参数
     * @param after  原后像的无损传输参数
     * @return 写入行数
     */
    int insertCompressed(@Param("et") InventoryRepairItem item,
                         @Param("before") MigrationCompressedAuditPayload before,
                         @Param("after") MigrationCompressedAuditPayload after);

    /**
     * 沿原Mapper的SqlSessionFactory批量写入类型7审计，参与调用方Spring事务。
     *
     * @param items 同页对象及页摘要，原实体保留给ASSIGN_ID和事务内统计使用
     * @return 是否全部保存成功
     */
    default boolean insertCompressedItems(List<InventoryRepairItem> items) {
        if (items.isEmpty()) {
            return false;
        }
        MapperProxyMetadata proxy = MybatisUtils.getMapperProxy(this);
        SqlSessionFactory factory = MybatisUtils.getSqlSessionFactory(proxy.getSqlSession());
        Environment environment = factory.getConfiguration().getEnvironment();
        // 新批量SqlSession只能借用原Spring事务绑定连接，禁止脱离业务/游标事务独立提交。
        if (!TransactionSynchronizationManager.isActualTransactionActive() || environment == null
                || !(environment.getTransactionFactory() instanceof SpringManagedTransactionFactory)
                || !TransactionSynchronizationManager.hasResource(environment.getDataSource())) {
            throw new IllegalStateException("REPAIR_AUDIT_TRANSACTION_REQUIRED");
        }
        return SqlHelper.retBool(MybatisBatchUtils.execute(factory, items,
                InventoryRepairItemMapper.class.getName() + ".insertCompressed", item -> {
                    MigrationCompressedAuditPayload before = MigrationAuditPayloadCodec.compress(item.getBeforePayload());
                    MigrationCompressedAuditPayload after = Objects.equals(item.getBeforePayload(), item.getAfterPayload())
                            ? before : MigrationAuditPayloadCodec.compress(item.getAfterPayload());
                    return Map.of("et", item, "before", before, "after", after);
                }));
    }
}
